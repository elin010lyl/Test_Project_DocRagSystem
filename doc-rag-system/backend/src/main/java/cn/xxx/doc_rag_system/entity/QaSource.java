package cn.xxx.doc_rag_system.entity;

/**
 * qa_source 来源引用快照表实体，字段对齐 doc_rag_system.sql 第 5 节。
 * ADR-06：文档名/位置/摘录均为入库时快照，下架/删除后历史答案来源仍可读。
 */
public class QaSource {

    private Long id;
    private Long qaRecordId;
    private Long segmentId;
    private String docTitleSnapshot;
    private String locationSnapshot;
    private String snippet;
    private Integer seq;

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

    public Long getSegmentId() {
        return segmentId;
    }

    public void setSegmentId(Long segmentId) {
        this.segmentId = segmentId;
    }

    public String getDocTitleSnapshot() {
        return docTitleSnapshot;
    }

    public void setDocTitleSnapshot(String docTitleSnapshot) {
        this.docTitleSnapshot = docTitleSnapshot;
    }

    public String getLocationSnapshot() {
        return locationSnapshot;
    }

    public void setLocationSnapshot(String locationSnapshot) {
        this.locationSnapshot = locationSnapshot;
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
