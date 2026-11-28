package cn.xxx.doc_rag_system.entity;

import java.time.LocalDateTime;

/**
 * feedback 反馈表实体，字段对齐 doc_rag_system.sql 第 6 节。
 * qa_record_id 唯一（uk_feedback_record）实现"同一问答限一条反馈"（ADR-04）；
 * review_status：pending/confirmed/ignored，复核留痕 reviewed_by/reviewed_at（FR-反馈-02）。
 */
public class Feedback {

    private Long id;
    private Long qaRecordId;
    private Long studentId;
    private String type;
    private String comment;
    private LocalDateTime createdAt;
    private String reviewStatus;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getQaRecordId() {
        return qaRecordId;
    }

    public void setQaRecordId(Long qaRecordId) {
        this.qaRecordId = qaRecordId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(String reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public Long getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(Long reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }
}
