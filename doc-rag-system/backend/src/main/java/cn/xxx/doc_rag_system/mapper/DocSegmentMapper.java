package cn.xxx.doc_rag_system.mapper;

import cn.xxx.doc_rag_system.entity.DocSegment;
import cn.xxx.doc_rag_system.rag.IndexEntry;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

/**
 * doc_segment 片段表 Mapper（MOD-03 解析落库 + MOD-04 启动重建索引查询）。
 * 唯一约束 uk_seg_doc_seq(document_id, seq)；历史 qa_source 通过 FK 引用片段，
 * 重新解析时若被引用则保留旧行、新片段 seq 顺延（KnowledgeService 决策）。
 */
@Mapper
public interface DocSegmentMapper {

    @Insert("""
            INSERT INTO doc_segment(document_id, seq, location, content, token_count)
            VALUES(#{documentId}, #{seq}, #{location}, #{content}, #{tokenCount})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(DocSegment segment);

    @Select("SELECT COALESCE(MAX(seq), 0) FROM doc_segment WHERE document_id = #{documentId}")
    int maxSeq(Long documentId);

    @Delete("DELETE FROM doc_segment WHERE document_id = #{documentId}")
    int deleteByDocumentId(Long documentId);

    /** 重新解析前检查：历史 qa_source 是否仍引用本文档片段（引用则不能物理删除旧行，ADR-06） */
    @Select("""
            SELECT COUNT(*) FROM qa_source qs
            JOIN doc_segment ds ON qs.segment_id = ds.id
            WHERE ds.document_id = #{documentId}
            """)
    int countQaSourceRefs(Long documentId);

    /** 启动重建索引：全部"已发布且未删除"文档的片段（BR-文档-01，双保险之一） */
    @Select("""
            SELECT s.id AS segment_id, s.document_id AS document_id,
                   d.title AS doc_title, s.location AS location, s.content AS content
            FROM doc_segment s
            JOIN document d ON s.document_id = d.id
            WHERE d.status = 'published' AND d.deleted = 0
            ORDER BY s.document_id, s.seq
            """)
    List<IndexEntry> findPublishedForIndex();

    /** 启动一致性校验：当前全部"已发布且未删除"片段的 id 集合，用于清理索引中残留的陈旧条目 */
    @Select("""
            SELECT s.id FROM doc_segment s
            JOIN document d ON s.document_id = d.id
            WHERE d.status = 'published' AND d.deleted = 0
            """)
    List<Long> findPublishedSegmentIds();
}
