package cn.xxx.doc_rag_system.service;

import cn.xxx.doc_rag_system.common.BizException;
import cn.xxx.doc_rag_system.common.ErrorCode;
import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.dto.DocumentVO;
import cn.xxx.doc_rag_system.dto.ReviewRequest;
import cn.xxx.doc_rag_system.entity.AuditLog;
import cn.xxx.doc_rag_system.entity.Document;
import cn.xxx.doc_rag_system.mapper.AuditLogMapper;
import cn.xxx.doc_rag_system.mapper.DocumentMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * MOD-02 文档审核（管理员）。
 * 业务规则：自审拒绝（B0106/BR-文档-03）、驳回原因必填（B0107/BR-文档-04）、
 * 并发仅第一个成功（B0108/BR-文档-06/ADR-05 条件更新）。
 * 审核通过 → parsing，事务提交后触发异步解析（M4，设计书 ST-02/图-2a）。
 */
@Service
public class ReviewService {

    private final DocumentMapper documentMapper;
    private final AuditLogMapper auditLogMapper;
    private final KnowledgeService knowledgeService;

    public ReviewService(DocumentMapper documentMapper, AuditLogMapper auditLogMapper,
                         KnowledgeService knowledgeService) {
        this.documentMapper = documentMapper;
        this.auditLogMapper = auditLogMapper;
        this.knowledgeService = knowledgeService;
    }

    /** API-08 待审核列表 */
    public List<DocumentVO> pending() {
        return documentMapper.findPending();
    }

    /** API-09 审核（通过/驳回） */
    @Transactional
    public DocumentVO review(LoginUser loginUser, Long id, ReviewRequest req) {
        if (req == null || req.getApprove() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "缺少审核结论（approve 必填）");
        }
        Document doc = documentMapper.findById(id);
        // 前置 status='pending' 且 deleted=0；不满足按 B0108 提示刷新（设计书 API-09）
        if (doc == null || Boolean.TRUE.equals(doc.getDeleted())) {
            throw new BizException(ErrorCode.DOC_ALREADY_PROCESSED, "文档不存在或已被处理");
        }
        // 自审拒绝（BR-文档-03）
        if (doc.getUploaderId().equals(loginUser.getId())) {
            throw new BizException(ErrorCode.DOC_SELF_REVIEW);
        }
        boolean approve = req.getApprove();
        // 驳回原因先于状态更新校验（BR-文档-04）
        String reason = null;
        if (!approve) {
            reason = req.getReason() == null ? "" : req.getReason().trim();
            if (reason.isEmpty()) {
                throw new BizException(ErrorCode.REJECT_REASON_REQUIRED);
            }
        }
        int rows = approve ? documentMapper.approve(id) : documentMapper.reject(id, reason);
        if (rows == 0) {
            // 并发审核，另一管理员已处理（ADR-05）
            throw new BizException(ErrorCode.DOC_ALREADY_PROCESSED);
        }
        if (approve) {
            auditLogMapper.insert(new AuditLog(loginUser.getId(), "审核通过", "document", id,
                    "异步解析已触发"));
            // 事务提交后再入队解析：解析线程按"parsing"状态判定，未提交时读到 pending 会放弃（7.4）
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    knowledgeService.submitParse(id);
                }
            });
        } else {
            auditLogMapper.insert(new AuditLog(loginUser.getId(), "审核驳回", "document", id, reason));
        }
        return documentMapper.findVOById(id);
    }
}
