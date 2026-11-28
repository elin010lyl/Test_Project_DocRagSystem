package cn.xxx.doc_rag_system.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * API-15 POST /api/qa/ask 出参。
 * 降级不是错误响应：answer_type 标记降级类型（no_evidence / model_unavailable），
 * HTTP 200 保证记录可入库、可追溯（设计书 4.4 问答编排第 4 条、6.4 S0001 说明）；
 * 降级时 answer=null，message 为提示文案（6.3 API-15）。
 * recordSaved=false 表示记录保存失败，答案仍返回并提示"记录未保存"（FR-记录-01 异常处理）。
 */
public class AskResult {

    private Long recordId;
    private boolean recordSaved;
    private String answerType;
    private String answer;
    /** 降级提示文案（normal 时为空） */
    private String message;
    private List<QaSourceItem> sources = new ArrayList<>();

    public Long getRecordId() {
        return recordId;
    }

    public void setRecordId(Long recordId) {
        this.recordId = recordId;
    }

    public boolean isRecordSaved() {
        return recordSaved;
    }

    public void setRecordSaved(boolean recordSaved) {
        this.recordSaved = recordSaved;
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

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<QaSourceItem> getSources() {
        return sources;
    }

    public void setSources(List<QaSourceItem> sources) {
        this.sources = sources;
    }
}
