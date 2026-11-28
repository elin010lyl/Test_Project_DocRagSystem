package cn.xxx.doc_rag_system.service;

import cn.xxx.doc_rag_system.common.BizException;
import cn.xxx.doc_rag_system.common.ErrorCode;
import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.dto.DocumentVO;
import cn.xxx.doc_rag_system.entity.AuditLog;
import cn.xxx.doc_rag_system.entity.Document;
import cn.xxx.doc_rag_system.mapper.AuditLogMapper;
import cn.xxx.doc_rag_system.mapper.DocumentMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

/**
 * MOD-02 文档管理（教师侧 + 管理员侧文档操作）。
 * 业务规则：标题必填（B0101）、格式白名单（B0102）、大小 ≤20MB（B0103）、
 * 非草稿不能提交（B0104）、状态不符（B0105）、条件更新并发兜底（B0108/ADR-05）。
 * 数据权限：教师仅操作本人文档（BR-文档-02，7.1 第 3 条）。
 */
@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    /** BR-文档-09 白名单：.docx/.md/.pptx（.pdf 明确不支持） */
    private static final Set<String> ALLOWED_FORMATS = Set.of("docx", "md", "pptx");
    /** 20 × 1024 × 1024 = 20971520 字节（document 表 CHECK 约束同值） */
    private static final long MAX_SIZE_BYTES = 20L * 1024 * 1024;

    private final DocumentMapper documentMapper;
    private final AuditLogMapper auditLogMapper;
    private final KnowledgeService knowledgeService;
    private final Path uploadDir;

    public DocumentService(DocumentMapper documentMapper,
                           AuditLogMapper auditLogMapper,
                           KnowledgeService knowledgeService,
                           @Value("${app.upload-dir:uploads}") String uploadDir) {
        this.documentMapper = documentMapper;
        this.auditLogMapper = auditLogMapper;
        this.knowledgeService = knowledgeService;
        this.uploadDir = Path.of(uploadDir);
        try {
            Files.createDirectories(this.uploadDir);
        } catch (IOException e) {
            throw new IllegalStateException("上传目录创建失败：" + this.uploadDir, e);
        }
    }

    // ---------------- 教师侧（API-04/05/06/07） ----------------

    /** API-04 本人文档列表 */
    public List<DocumentVO> listMy(LoginUser loginUser) {
        return documentMapper.findByUploader(loginUser.getId());
    }

    /** API-05 上传文档（multipart），保存为草稿 */
    @Transactional
    public DocumentVO upload(LoginUser loginUser, String title, MultipartFile file) {
        String trimmedTitle = validateTitle(title);
        FilePart part = validateAndStore(file);
        Document doc = new Document();
        doc.setTitle(trimmedTitle);
        doc.setFileName(part.originalName());
        doc.setFilePath(part.storedName());
        doc.setFileFormat(part.format());
        doc.setFileSize(part.size());
        doc.setUploaderId(loginUser.getId());
        doc.setStatus("draft");
        documentMapper.insert(doc);
        return toVO(doc, loginUser.getName());
    }

    /** API-06 提交审核：draft → pending（ST-01） */
    @Transactional
    public DocumentVO submit(LoginUser loginUser, Long id) {
        Document doc = requireOwnedDocument(loginUser, id);
        if (documentMapper.submit(id) == 0) {
            // 条件更新未命中：非草稿（重复提交）
            throw new BizException(ErrorCode.DOC_DUPLICATE_SUBMIT);
        }
        audit(loginUser, "提交审核", id, null);
        return documentMapper.findVOById(id);
    }

    /** API-07 修改重传：rejected → pending，新版本覆盖旧版本（ST-06，驳回原因保留） */
    @Transactional
    public DocumentVO resubmit(LoginUser loginUser, Long id, String title, MultipartFile file) {
        Document doc = requireOwnedDocument(loginUser, id);
        if (!"rejected".equals(doc.getStatus())) {
            throw new BizException(ErrorCode.DOC_STATUS_INVALID, "仅【已驳回】状态的文档可以修改重传");
        }
        String oldStoredName = doc.getFilePath();
        String trimmedTitle = validateTitle(title);
        FilePart part = validateAndStore(file);
        doc.setTitle(trimmedTitle);
        doc.setFileName(part.originalName());
        doc.setFilePath(part.storedName());
        doc.setFileFormat(part.format());
        doc.setFileSize(part.size());
        if (documentMapper.resubmit(doc) == 0) {
            throw new BizException(ErrorCode.DOC_STATUS_INVALID, "仅【已驳回】状态的文档可以修改重传");
        }
        audit(loginUser, "提交审核", id, "修改重传（新版本覆盖旧版本）");
        deleteFileQuietly(oldStoredName); // 新版本已入库，清理旧版本物理文件
        return documentMapper.findVOById(id);
    }

    // ---------------- 管理员侧（API-10/11/12/13/14） ----------------

    /** API-10 全部文档 */
    public List<DocumentVO> listAll() {
        return documentMapper.findAll();
    }

    // ---------------- 文档原文查看（审核/管理场景，API-21） ----------------

    /** 文件打开结果：存储路径 + 原始文件名 + 格式 */
    public record OpenedFile(Path path, String fileName, String format) {}

    /**
     * 查看文档原文：管理员可查看任意未删除文档；教师仅可查看本人上传的文档。
     * 场景：审核前核对原文；路径规范化校验防目录穿越。
     */
    public OpenedFile openFile(LoginUser loginUser, Long id) {
        Document doc = documentMapper.findById(id);
        if (doc == null || Boolean.TRUE.equals(doc.getDeleted())) {
            throw new BizException(ErrorCode.DOC_STATUS_INVALID, "文档不存在或已删除");
        }
        if ("teacher".equals(loginUser.getRole()) && !doc.getUploaderId().equals(loginUser.getId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "教师仅可查看本人上传的文档");
        }
        Path base = uploadDir.toAbsolutePath().normalize();
        Path path = base.resolve(doc.getFilePath()).normalize();
        if (!path.startsWith(base) || !Files.exists(path)) {
            throw new BizException(ErrorCode.DOC_STATUS_INVALID, "文档文件不存在或已丢失");
        }
        return new OpenedFile(path, doc.getFileName(), doc.getFileFormat());
    }

    /** API-11 下架：published → offline（提交后移出检索索引，BR-文档-01） */
    @Transactional
    public DocumentVO offline(LoginUser loginUser, Long id) {
        requireDocument(id);
        if (documentMapper.offline(id) == 0) {
            throw stateOrConcurrent(id, "published");
        }
        audit(loginUser, "下架", id, null);
        afterCommit(() -> knowledgeService.removeFromIndex(id));
        return documentMapper.findVOById(id);
    }

    /** API-12 重新上架：offline → parsing（解析成功后恢复已发布，M4） */
    @Transactional
    public DocumentVO republish(LoginUser loginUser, Long id) {
        requireDocument(id);
        if (documentMapper.republish(id) == 0) {
            throw stateOrConcurrent(id, "offline");
        }
        audit(loginUser, "重新上架", id, null);
        afterCommit(() -> knowledgeService.submitParse(id));
        return documentMapper.findVOById(id);
    }

    /** API-13 重试解析：parse_failed → parsing（Q-01 已确认仅管理员） */
    @Transactional
    public DocumentVO retryParse(LoginUser loginUser, Long id) {
        requireDocument(id);
        if (documentMapper.retryParse(id) == 0) {
            throw stateOrConcurrent(id, "parse_failed");
        }
        audit(loginUser, "重试解析", id, null);
        afterCommit(() -> knowledgeService.submitParse(id));
        return documentMapper.findVOById(id);
    }

    /** API-14 逻辑删除：deleted 0 → 1（任意未删除态，记录保留不再召回） */
    @Transactional
    public DocumentVO delete(LoginUser loginUser, Long id) {
        requireDocument(id);
        if (documentMapper.markDeleted(id) == 0) {
            throw new BizException(ErrorCode.DOC_STATUS_INVALID, "该文档已删除，不可再执行任何操作");
        }
        audit(loginUser, "逻辑删除", id, null);
        afterCommit(() -> knowledgeService.removeFromIndex(id));
        return documentMapper.findVOById(id);
    }

    /** 事务提交后执行（索引维护与解析入队须在状态变更提交后进行，7.4 第 2 条） */
    private void afterCommit(Runnable action) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    // ---------------- 内部方法 ----------------

    /** 教师操作前置：文档存在且属于本人（BR-文档-02） */
    private Document requireOwnedDocument(LoginUser loginUser, Long id) {
        Document doc = documentMapper.findById(id);
        if (doc == null || Boolean.TRUE.equals(doc.getDeleted())) {
            throw new BizException(ErrorCode.DOC_STATUS_INVALID, "文档不存在或已删除");
        }
        if (!doc.getUploaderId().equals(loginUser.getId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权限操作他人文档");
        }
        return doc;
    }

    private void requireDocument(Long id) {
        Document doc = documentMapper.findById(id);
        if (doc == null) {
            throw new BizException(ErrorCode.DOC_STATUS_INVALID, "文档不存在或已删除");
        }
    }

    /**
     * 区分"状态不符"（先查可知，B0105）与"并发未命中"（B0108）。
     * 条件更新未命中时文档必已被他人改动 → 按 B0108 提示刷新（ADR-05）。
     */
    private BizException stateOrConcurrent(Long id, String expectedStatus) {
        Document doc = documentMapper.findById(id);
        if (doc == null) {
            return new BizException(ErrorCode.DOC_STATUS_INVALID, "文档不存在或已删除");
        }
        if (Boolean.TRUE.equals(doc.getDeleted())) {
            return new BizException(ErrorCode.DOC_STATUS_INVALID, "该文档已删除，不可再执行任何操作");
        }
        if (!expectedStatus.equals(doc.getStatus())) {
            return new BizException(ErrorCode.DOC_STATUS_INVALID,
                    "当前状态不允许该操作（文档当前状态：" + doc.getStatus() + "）");
        }
        return new BizException(ErrorCode.DOC_ALREADY_PROCESSED);
    }

    private String validateTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new BizException(ErrorCode.DOC_TITLE_REQUIRED);
        }
        return title.trim();
    }

    /** 校验并存储上传文件：白名单 + 大小限制（服务端二次校验，不信任前端 accept） */
    private FilePart validateAndStore(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请选择要上传的文件");
        }
        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dotIndex = originalName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == originalName.length() - 1) {
            throw new BizException(ErrorCode.DOC_FORMAT_INVALID, "文件缺少扩展名：仅支持 .docx/.md/.pptx");
        }
        String format = originalName.substring(dotIndex + 1).toLowerCase();
        if (!ALLOWED_FORMATS.contains(format)) {
            throw new BizException(ErrorCode.DOC_FORMAT_INVALID,
                    "不支持的文件格式 ." + format + "：首批仅支持 .docx/.md，补充支持 .pptx，.pdf 本期不支持");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new BizException(ErrorCode.DOC_SIZE_EXCEEDED,
                    "文件超过大小上限：单份不能超过 20MB（当前约 "
                            + String.format("%.1f", file.getSize() / 1024.0 / 1024.0) + "MB）");
        }
        String storedName = UUID.randomUUID() + "." + format;
        try {
            file.transferTo(uploadDir.resolve(storedName).toAbsolutePath());
        } catch (IOException e) {
            log.error("文件保存失败：{}", originalName, e);
            throw new BizException(ErrorCode.INTERNAL_ERROR, "文件保存失败，请稍后重试");
        }
        return new FilePart(originalName, storedName, format, file.getSize());
    }

    private void deleteFileQuietly(String storedName) {
        if (storedName == null || storedName.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(uploadDir.resolve(storedName));
        } catch (IOException e) {
            log.warn("旧版本文件清理失败（不影响业务）：{}", storedName);
        }
    }

    private void audit(LoginUser operator, String action, Long docId, String detail) {
        auditLogMapper.insert(new AuditLog(operator.getId(), action, "document", docId, detail));
    }

    private DocumentVO toVO(Document doc, String uploaderName) {
        DocumentVO vo = new DocumentVO();
        vo.setId(doc.getId());
        vo.setTitle(doc.getTitle());
        vo.setFileName(doc.getFileName());
        vo.setFileFormat(doc.getFileFormat());
        vo.setFileSize(doc.getFileSize());
        vo.setUploaderId(doc.getUploaderId());
        vo.setUploaderName(uploaderName);
        vo.setStatus(doc.getStatus());
        vo.setDeleted(doc.getDeleted());
        vo.setRejectReason(doc.getRejectReason());
        vo.setFailReason(doc.getFailReason());
        vo.setExcerpt(doc.getExcerpt());
        vo.setCreatedAt(doc.getCreatedAt());
        vo.setSubmittedAt(doc.getSubmittedAt());
        vo.setPublishedAt(doc.getPublishedAt());
        return vo;
    }

    /** 上传文件三元组：原始名 / 存储名 / 格式 / 字节数 */
    private record FilePart(String originalName, String storedName, String format, long size) {
    }
}
