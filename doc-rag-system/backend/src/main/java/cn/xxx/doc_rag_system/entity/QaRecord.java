package cn.xxx.doc_rag_system.entity;

import java.time.LocalDateTime;

/**
 * qa_record 问答记录表实体，字段对齐 doc_rag_system.sql 第 4 节。
 * answer_type：normal / no_evidence / model_unavailable（正常与两类降级统一入库，FR-记录-01）；
 * 降级时 answer 为空，由 answer_type 标记（无依据不编造，BR-降级-01）。
 */
public class QaRecord {

    private Long id;
    private Long studentId;
    private String question;
    private String answerType;
    private String answer;
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getAnswerType() {
        return answerType;
    }

    public void setAnswerType(String answerType) {
        this.answerType = answerType;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
