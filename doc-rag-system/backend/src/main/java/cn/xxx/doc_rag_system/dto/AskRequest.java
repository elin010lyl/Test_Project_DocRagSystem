package cn.xxx.doc_rag_system.dto;

/**
 * API-15 POST /api/qa/ask 入参：{ question }。
 */
public class AskRequest {

    private String question;

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }
}
