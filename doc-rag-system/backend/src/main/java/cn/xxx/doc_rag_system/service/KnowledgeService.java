package cn.xxx.doc_rag_system.service;

import cn.xxx.doc_rag_system.config.RagProperties;
import cn.xxx.doc_rag_system.entity.AuditLog;
import cn.xxx.doc_rag_system.entity.DocSegment;
import cn.xxx.doc_rag_system.entity.Document;
import cn.xxx.doc_rag_system.mapper.AuditLogMapper;
import cn.xxx.doc_rag_system.mapper.DocSegmentMapper;
import cn.xxx.doc_rag_system.mapper.DocumentMapper;
import cn.xxx.doc_rag_system.parser.DocumentParser;
import cn.xxx.doc_rag_system.parser.ParsedSegment;
import cn.xxx.doc_rag_system.rag.EmbeddingClient;
import cn.xxx.doc_rag_system.rag.IndexEntry;
import cn.xxx.doc_rag_system.rag.InMemoryVectorIndex;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * MOD-03 知识库处理（M4）：解析 → 分段 → 向量化 → 写 doc_segment → 更新内存索引并落盘。
 * 流程约束（设计书 5.5 第 4 条 / 7.4 第 2 条）：
 * - 解析为异步任务，仅允许从 parsing 迁出（审核通过 ST-02 / 重新上架 ST-07 / 重试解析 ST-08 触发）；
 * - 成功：事务内写片段 + status=published（条件更新），提交后刷新内存索引并落盘（ST-04）；
 * - 失败：status=parse_failed + fail_reason，索引不收录（ST-05）；
 * - 单线程执行器串行化解析任务，避免并发解析竞态写索引；
 * - 重新解析遇历史 qa_source 引用旧片段时保留旧行、新片段 seq 顺延（ADR-06 历史可读）。
 */
@Service
public class KnowledgeService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);
    /** fail_reason VARCHAR(500) */
    private static final int REASON_MAX = 500;
    /** excerpt VARCHAR(500) */
    private static final int EXCERPT_MAX = 500;

    private final DocumentMapper documentMapper;
    private final DocSegmentMapper docSegmentMapper;
    private final AuditLogMapper auditLogMapper;
    private final DocumentParser documentParser;
    private final EmbeddingClient embeddingClient;
    private final InMemoryVectorIndex vectorIndex;
    private final TransactionTemplate tx;
    private final Path uploadDir;
    private final Path vectorStoreFile;

    /** 串行解析线程（守护线程，随应用退出） */
    private final ExecutorService parseExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "doc-parse");
        t.setDaemon(true);
        return t;
    });

    public KnowledgeService(DocumentMapper documentMapper,
                            DocSegmentMapper docSegmentMapper,
                            AuditLogMapper auditLogMapper,
                            DocumentParser documentParser,
                            EmbeddingClient embeddingClient,
                            InMemoryVectorIndex vectorIndex,
                            PlatformTransactionManager transactionManager,
                            @Value("${app.upload-dir:uploads}") String uploadDir,
                            RagProperties ragProperties) {
        this.documentMapper = documentMapper;
        this.docSegmentMapper = docSegmentMapper;
        this.auditLogMapper = auditLogMapper;
        this.documentParser = documentParser;
        this.embeddingClient = embeddingClient;
        this.vectorIndex = vectorIndex;
        this.tx = new TransactionTemplate(transactionManager);
        this.uploadDir = Path.of(uploadDir);
        this.vectorStoreFile = Path.of(ragProperties.getVectorStoreDir()).resolve("index.json");
    }

    // ---------------- 对外触发入口（非阻塞） ----------------

    /** 解析任务入队（审核通过 / 重新上架 / 重试解析后调用；任务执行时再校验状态） */
    public void submitParse(Long documentId) {
        log.info("文档解析任务入队：documentId={}", documentId);
        parseExecutor.submit(() -> parseDocument(documentId));
    }

    /** 下架/逻辑删除后立即移出索引并落盘（BR-文档-01：仅"已发布"可召回） */
    public void removeFromIndex(Long documentId) {
        if (vectorIndex.hasDocument(documentId)) {
            vectorIndex.removeDocument(documentId);
            persistIndexQuietly();
            log.info("文档已移出检索索引：documentId={}", documentId);
        }
    }

    // ---------------- 启动恢复 ----------------

    @PostConstruct
    void restore() {
        // 1) 优先从落盘文件恢复内存索引（8.1：vector-store 重启重建）
        boolean restored = false;
        try {
            restored = vectorIndex.loadIfExists(vectorStoreFile);
        } catch (IOException e) {
            log.warn("向量索引落盘文件读取失败，将尝试重建：{}", e.getMessage());
        }
        // 2) 落盘索引与数据库一致性校验：清理已不存在片段的陈旧引用
        //    （数据库重置/片段被物理删除等场景，避免 qa_source FK 约束失败，BUG-M6-01）
        if (restored) {
            try {
                List<Long> validIds = docSegmentMapper.findPublishedSegmentIds();
                int removed = vectorIndex.pruneStaleEntries(new java.util.HashSet<>(validIds));
                if (removed > 0) {
                    persistIndexQuietly();
                }
            } catch (Exception e) {
                log.warn("索引一致性校验失败（不阻塞启动，提问可能走降级）：{}", e.getMessage());
            }
        }
        // 3) 无落盘文件时从 DB 重建（需 API Key；片段向量不落库，只能重新向量化，ADR-03）
        if (!restored && embeddingClient.isConfigured()) {
            rebuildFromDatabase();
        }
        // 4) 重启时中断在 parsing 的文档重新入队（自愈；无 Key 时解析会失败置 parse_failed）
        List<Document> stuck = documentMapper.findByStatus("parsing");
        for (Document doc : stuck) {
            log.info("发现重启前未完成的解析任务，重新入队：documentId={}", doc.getId());
            submitParse(doc.getId());
        }
    }

    /** 从 DB 全量重建索引（published 片段重新向量化） */
    private void rebuildFromDatabase() {
        try {
            List<IndexEntry> rows = docSegmentMapper.findPublishedForIndex();
            if (rows.isEmpty()) {
                log.info("知识库暂无已发布片段，索引为空");
                return;
            }
            List<float[]> vectors = embeddingClient.embed(rows.stream().map(IndexEntry::getContent).toList());
            for (int i = 0; i < rows.size(); i++) {
                rows.get(i).setVector(vectors.get(i));
            }
            // 按文档分组重建
            byDocument(rows).forEach(vectorIndex::replaceDocument);
            persistIndexQuietly();
            log.info("向量索引已从数据库重建：{} 个片段", rows.size());
        } catch (Exception e) {
            log.warn("启动重建向量索引失败（提问将走降级，解析成功后自动恢复）：{}", e.getMessage());
        }
    }

    private java.util.Map<Long, List<IndexEntry>> byDocument(List<IndexEntry> rows) {
        java.util.Map<Long, List<IndexEntry>> map = new java.util.HashMap<>();
        for (IndexEntry row : rows) {
            map.computeIfAbsent(row.getDocumentId(), id -> new ArrayList<>()).add(row);
        }
        return map;
    }

    @PreDestroy
    void shutdown() {
        parseExecutor.shutdownNow();
    }

    // ---------------- 解析主流程 ----------------

    void parseDocument(Long documentId) {
        Document doc = documentMapper.findById(documentId);
        if (doc == null || Boolean.TRUE.equals(doc.getDeleted()) || !"parsing".equals(doc.getStatus())) {
            return; // 状态已变（删除/重复触发），直接放弃（7.4：只允许从 parsing 迁出）
        }
        log.info("开始解析文档：id={} title={} format={}", doc.getId(), doc.getTitle(), doc.getFileFormat());
        try {
            doParse(doc);
        } catch (Exception e) {
            String reason = EmbeddingClient.rootMessage(e);
            log.error("文档解析失败：id={} 原因：{}", documentId, reason, e);
            failQuietly(documentId, reason);
        }
    }

    private void doParse(Document doc) throws IOException {
        Path file = uploadDir.resolve(doc.getFilePath()).toAbsolutePath();
        if (!Files.exists(file)) {
            throw new IOException("原始文件不存在：" + doc.getFilePath());
        }
        // ① 解析 + 分段（~500 字符，重叠 50，保留标题/页码定位）
        List<ParsedSegment> parsed = documentParser.parse(file, doc.getFileFormat());
        if (parsed.isEmpty()) {
            throw new IOException("未解析到有效文本内容（文件可能为空或仅含图片）");
        }
        // ② 向量化（批量，失败抛异常 → parse_failed）
        List<float[]> vectors = embeddingClient.embed(parsed.stream().map(ParsedSegment::content).toList());
        // ③ 事务内：写 doc_segment + status=published（条件更新，ST-04）
        String excerpt = buildExcerpt(parsed);
        boolean keepOldRows = docSegmentMapper.countQaSourceRefs(doc.getId()) > 0;
        List<Long> segmentIds = tx.execute(status -> insertSegmentsAndPublish(doc, parsed, keepOldRows));
        if (segmentIds == null) {
            throw new IllegalStateException("解析结果保存事务未执行");
        }
        // ④ 提交后刷新内存索引并落盘（仅"已发布"入索引，双保险再校验）
        List<IndexEntry> entries = new ArrayList<>(parsed.size());
        for (int i = 0; i < parsed.size(); i++) {
            entries.add(new IndexEntry(segmentIds.get(i), doc.getId(), doc.getTitle(),
                    parsed.get(i).location(), parsed.get(i).content(), vectors.get(i)));
        }
        vectorIndex.replaceDocument(doc.getId(), entries);
        persistIndexQuietly();
        audit(null, "解析成功", doc.getId(), "共 " + parsed.size() + " 个片段");
        log.info("文档解析成功：id={} 片段={} 旧片段保留={}", doc.getId(), parsed.size(), keepOldRows);
    }

    /** 事务体：写片段（历史被引用则 seq 顺延保留旧行）+ 条件更新 published；返回新片段 id 列表 */
    private List<Long> insertSegmentsAndPublish(Document doc, List<ParsedSegment> parsed, boolean keepOldRows) {
        int seqOffset = 0;
        if (keepOldRows) {
            seqOffset = docSegmentMapper.maxSeq(doc.getId());
        } else {
            docSegmentMapper.deleteByDocumentId(doc.getId());
        }
        List<Long> ids = new ArrayList<>(parsed.size());
        for (int i = 0; i < parsed.size(); i++) {
            ParsedSegment ps = parsed.get(i);
            DocSegment row = new DocSegment();
            row.setDocumentId(doc.getId());
            row.setSeq(seqOffset + ps.seq());
            row.setLocation(ps.location());
            row.setContent(ps.content());
            row.setTokenCount(ps.tokenCount());
            docSegmentMapper.insert(row);
            ids.add(row.getId());
        }
        int updated = documentMapper.markPublished(doc.getId(), buildExcerpt(parsed));
        if (updated == 0) {
            throw new IllegalStateException("文档状态已变更（非解析中/已删除），放弃本次解析结果");
        }
        return ids;
    }

    /** 解析失败收尾：parse_failed + 审计（条件更新未命中说明文档已被删除等，跳过审计） */
    private void failQuietly(Long documentId, String reason) {
        int updated = documentMapper.markParseFailed(documentId,
                reason.length() > REASON_MAX ? reason.substring(0, REASON_MAX - 1) + "…" : reason);
        vectorIndex.removeDocument(documentId); // 失败不留旧版本于索引（重传场景）
        if (updated > 0) {
            audit(null, "解析失败", documentId, reason);
            persistIndexQuietly();
        }
    }

    private void audit(Long operatorId, String action, Long docId, String detail) {
        try {
            auditLogMapper.insert(new AuditLog(operatorId, action, "document", docId, detail));
        } catch (Exception e) {
            log.warn("解析审计写入失败（不影响业务）：{}", e.getMessage());
        }
    }

    private void persistIndexQuietly() {
        try {
            vectorIndex.save(vectorStoreFile);
        } catch (IOException e) {
            log.error("向量索引落盘失败（内存索引仍可用，重启后需重建）：{}", e.getMessage());
        }
    }

    /** 摘要：首个片段前 200 字符（excerpt 列展示用） */
    private String buildExcerpt(List<ParsedSegment> parsed) {
        String text = parsed.get(0).content().replaceAll("\\s+", " ").trim();
        return text.length() > 200 ? text.substring(0, 200) + "…" : text;
    }
}
