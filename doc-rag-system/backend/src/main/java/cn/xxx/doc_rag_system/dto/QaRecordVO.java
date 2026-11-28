package cn.xxx.doc_rag_system.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 问答记录出参（API-16 /api/records/my、API-17 /api/records/all）。
 * MyBatis 映射用平铺字段 fb*（@JsonIgnore），序列化时组装为嵌套 feedback 对象
 * （结构与原型 r.feedback.type 一致）；无反馈时 feedback 为 null。
 */
public class QaRecordVO {

    private Long id;
    private Long studentId;
    private String studentName;
    private String question;
    private String answerType;
    private String answer;
    private LocalDateTime createdAt;

    /** 反馈平铺字段（LEFT JOIN feedback） */
    @JsonIgnore
    private String fbType;
    @JsonIgnore
    private String fbComment;
    @JsonIgnore
    private LocalDateTime fbCreatedAt;

    /** 来源引用快照（qa_source），M3 阶段检索未接入恒为空，M4 填充 */
    private List<QaSourceItem> sources = new ArrayList<>();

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

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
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

    public String getFbType() {
        return fbType;
    }

    public void setFbType(String fbType) {
        this.fbType = fbType;
    }

    public String getFbComment() {
        return fbComment;
    }

    public void setFbComment(String fbComment) {
        this.fbComment = fbComment;
    }

    public LocalDateTime getFbCreatedAt() {
        return fbCreatedAt;
    }

    public void setFbCreatedAt(LocalDateTime fbCreatedAt) {
        this.fbCreatedAt = fbCreatedAt;
    }

    public List<QaSourceItem> getSources() {
        return sources;
    }

    public void setSources(List<QaSourceItem> sources) {
        this.sources = sources;
    }

    /** 嵌套反馈对象（原型/设计书出参结构：{type, comment, createdAt}） */
    public Map<String, Object> getFeedback() {
        if (fbType == null) {
            return null;
        }
        Map<String, Object> fb = new LinkedHashMap<>();
        fb.put("type", fbType);
        fb.put("comment", fbComment);
        fb.put("createdAt", fbCreatedAt);
        return fb;
    }
}
