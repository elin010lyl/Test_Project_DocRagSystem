package cn.xxx.doc_rag_system.dto;

/**
 * API-20 POST /api/feedbacks/{id}/review 入参：{ result }。
 * result 取值 confirmed / ignored（BR-反馈-02，仅管理员）。
 */
public class FeedbackReviewRequest {

    private String result;

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }
}
