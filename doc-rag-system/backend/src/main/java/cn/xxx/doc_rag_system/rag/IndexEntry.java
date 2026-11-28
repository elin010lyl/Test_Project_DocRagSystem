package cn.xxx.doc_rag_system.rag;

/**
 * 向量索引条目：一条已发布文档片段及其向量。
 * docTitle 为入索引时的快照（ADR-06 同思路：检索/来源组装不依赖后续连表）。
 * 同时作为索引落盘 JSON 的行结构（vector-store/index.json）与启动重建查询的出参。
 */
public class IndexEntry {

    private Long segmentId;
    private Long documentId;
    private String docTitle;
    private String location;
    private String content;
    private float[] vector;

    public IndexEntry() {
    }

    public IndexEntry(Long segmentId, Long documentId, String docTitle,
                      String location, String content, float[] vector) {
        this.segmentId = segmentId;
        this.documentId = documentId;
        this.docTitle = docTitle;
        this.location = location;
        this.content = content;
        this.vector = vector;
    }

    public Long getSegmentId() {
        return segmentId;
    }

    public void setSegmentId(Long segmentId) {
        this.segmentId = segmentId;
    }

    public Long getDocumentId() {
        return documentId;
    }

    public void setDocumentId(Long documentId) {
        this.documentId = documentId;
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

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public float[] getVector() {
        return vector;
    }

    public void setVector(float[] vector) {
        this.vector = vector;
    }
}
