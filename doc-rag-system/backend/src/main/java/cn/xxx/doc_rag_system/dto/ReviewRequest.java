package cn.xxx.doc_rag_system.dto;

/**
 * API-09 审核请求体：{ "approve": true } 或 { "approve": false, "reason": "必填" }。
 */
public class ReviewRequest {

    /** true=通过，false=驳回 */
    private Boolean approve;
    /** 驳回原因（驳回时必填，BR-文档-04） */
    private String reason;

    public Boolean getApprove() {
        return approve;
    }

    public void setApprove(Boolean approve) {
        this.approve = approve;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
