package cn.xxx.doc_rag_system.parser;

/**
 * 解析分段结果（写入 doc_segment 前的中间结构）。
 * tokenCount 以字符数近似（中文语料字符≈token 量级，作为分段调参记录，设计书 5.4 token_count 备注）。
 */
public record ParsedSegment(int seq, String location, String content, int tokenCount) {
}
