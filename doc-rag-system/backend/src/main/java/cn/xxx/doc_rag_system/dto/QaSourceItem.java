package cn.xxx.doc_rag_system.dto;

/**
 * 来源引用项（qa_source 快照，ADR-06）：文档名/位置/摘录均为入库时快照，
 * 文档后续下架/删除不影响历史记录可读（BR-文档-07）。
 */
public class QaSourceItem {

    private Long qaRecordId;
    private String docTitle;
    private String location;
    private String snippet;
    private Integer seq;

    public Long getQaRecordId() {
        return qaRecordId;
    }

    public void setQaRecordId(Long qaRecordId) {
        this.qaRecordId = qaRecordId;
    }

    public String getDocTitle() {
        return docTitle;
    }

    public void setDocTitle(String docTitle) {
        this.docTitle = docTitle;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getSnippet() {
        return snippet;
    }

    public void setSnippet(String snippet) {
        this.snippet = snippet;
    }

    public Integer getSeq() {
        return seq;
    }

    public void setSeq(Integer seq) {
        this.seq = seq;
    }
}
