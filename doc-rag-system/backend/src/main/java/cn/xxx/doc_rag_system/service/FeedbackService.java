package cn.xxx.doc_rag_system.service;

import cn.xxx.doc_rag_system.common.BizException;
import cn.xxx.doc_rag_system.common.ErrorCode;
import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.dto.FeedbackRequest;
import cn.xxx.doc_rag_system.dto.FeedbackReviewRequest;
import cn.xxx.doc_rag_system.dto.FeedbackVO;
import cn.xxx.doc_rag_system.entity.AuditLog;
import cn.xxx.doc_rag_system.entity.Feedback;
import cn.xxx.doc_rag_system.entity.QaRecord;
import cn.xxx.doc_rag_system.mapper.AuditLogMapper;
import cn.xxx.doc_rag_system.mapper.FeedbackMapper;
import cn.xxx.doc_rag_system.mapper.QaRecordMapper;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * MOD-06 反馈管理（FR-反馈-01/02）。
 * - 提交：类型必选（B0301）、仅本人记录（B0401/BR-记录-01）、同一问答限一条
 *   （B0302 前置检查 + uk_feedback_record 唯一约束兜底，ADR-04）。
 * - 复核：仅管理员（拦截器，教师 → A0002，AC-反馈-02）；条件更新仅 pending 可复核（B0303）；
 *   复核写 audit_log 留痕（设计书 7.4 事务边界第 3 条）。
 */
@Service
public class FeedbackService {

    /** comment 入库上限（feedback.comment VARCHAR(500)） */
    private static final int COMMENT_MAX_LEN = 500;

    private final FeedbackMapper feedbackMapper;
    private final QaRecordMapper qaRecordMapper;
    private final AuditLogMapper auditLogMapper;

    public FeedbackService(FeedbackMapper feedbackMapper, QaRecordMapper qaRecordMapper,
                           AuditLogMapper auditLogMapper) {
        this.feedbackMapper = feedbackMapper;
        this.qaRecordMapper = qaRecordMapper;
        this.auditLogMapper = auditLogMapper;
    }

    /** API-18 POST /api/feedbacks（学生，本人记录） */
    @Transactional
    public FeedbackVO submit(LoginUser loginUser, FeedbackRequest req) {
        if (req == null || req.getQaRecordId() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "缺少问答记录 ID（qaRecordId 必填）");
        }
        String type = req.getType();
        if (!"useful".equals(type) && !"useless".equals(type)) {
            throw new BizException(ErrorCode.FEEDBACK_TYPE_REQUIRED);
        }
        String comment = req.getComment() == null ? null : req.getComment().trim();
        if (comment != null && comment.length() > COMMENT_MAX_LEN) {
            throw new BizException(ErrorCode.PARAM_INVALID, "备注不能超过 " + COMMENT_MAX_LEN + " 字");
        }

        QaRecord record = qaRecordMapper.findById(req.getQaRecordId());
        // 记录不存在或非本人统一按 B0401 提示，不泄露他人记录是否存在（BR-记录-01）
        if (record == null || !record.getStudentId().equals(loginUser.getId())) {
            throw new BizException(ErrorCode.RECORD_NOT_OWN);
        }
        if (feedbackMapper.findByRecordId(record.getId()) != null) {
            throw new BizException(ErrorCode.FEEDBACK_DUPLICATE);
        }

        Feedback feedback = new Feedback();
        feedback.setQaRecordId(record.getId());
        feedback.setStudentId(loginUser.getId());
        feedback.setType(type);
        feedback.setComment(comment);
        try {
            feedbackMapper.insert(feedback);
        } catch (DuplicateKeyException e) {
            // 并发双击等场景：唯一约束 uk_feedback_record 兜底（ADR-04）
            throw new BizException(ErrorCode.FEEDBACK_DUPLICATE);
        }
        return feedbackMapper.findVOById(feedback.getId());
    }

    /** API-19 GET /api/feedbacks/all（教师只读/管理员） */
    public List<FeedbackVO> list() {
        return feedbackMapper.findAll();
    }

    /** API-20 POST /api/feedbacks/{id}/review（仅管理员，拦截器保证） */
    @Transactional
    public FeedbackVO review(LoginUser loginUser, Long id, FeedbackReviewRequest req) {
        String result = req == null ? null : req.getResult();
        if (!"confirmed".equals(result) && !"ignored".equals(result)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "缺少复核结论（result 必填：confirmed/ignored）");
        }
        int rows = feedbackMapper.review(id, result, loginUser.getId());
        if (rows == 0) {
            // 已复核过（并发复核仅第一个成功，ADR-05 同款条件更新）
            throw new BizException(ErrorCode.FEEDBACK_ALREADY_REVIEWED);
        }
        auditLogMapper.insert(new AuditLog(loginUser.getId(), "复核反馈", "feedback", id,
                "confirmed".equals(result) ? "标记确认" : "忽略"));
        return feedbackMapper.findVOById(id);
    }
}
