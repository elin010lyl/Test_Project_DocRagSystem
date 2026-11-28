package cn.xxx.doc_rag_system.mapper;

import cn.xxx.doc_rag_system.dto.QaSourceItem;
import cn.xxx.doc_rag_system.entity.QaSource;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * qa_source 来源引用快照表 Mapper（M4 提问链路写入 + M3 查询读路径）。
 * 出参均为入库时快照（ADR-06），文档状态变化不影响历史记录。
 */
@Mapper
public interface QaSourceMapper {

    /** 提问链路写入来源快照（与 qa_record 同一事务，设计书 5.5 第 3 条） */
    @Insert("""
            INSERT INTO qa_source(qa_record_id, segment_id, doc_title_snapshot, location_snapshot, snippet, seq)
            VALUES(#{qaRecordId}, #{segmentId}, #{docTitleSnapshot}, #{locationSnapshot}, #{snippet}, #{seq})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(QaSource source);

    @Select("""
            <script>
            SELECT qa_record_id, doc_title_snapshot AS doc_title, location_snapshot AS location,
                   snippet, seq
            FROM qa_source
            WHERE qa_record_id IN
            <foreach collection="recordIds" item="rid" open="(" separator="," close=")">#{rid}</foreach>
            ORDER BY qa_record_id, seq
            </script>
            """)
    List<QaSourceItem> selectByRecordIds(@Param("recordIds") List<Long> recordIds);
}
