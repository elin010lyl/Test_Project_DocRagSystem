package cn.xxx.doc_rag_system.dto;

/**
 * API-18 POST /api/feedbacks 入参：{ qaRecordId, type, comment }。
 * type 必选 useful/useless（BR-反馈-01，缺失 → B0301）；comment 备注可选。
 */
public class FeedbackRequest {

    private Long qaRecordId;
    private String type;
    private String comment;

    public Long getQaRecordId() {
        return qaRecordId;
    }

    public void setQaRecordId(Long qaRecordId) {
        this.qaRecordId = qaRecordId;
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
}
