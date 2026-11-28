package cn.xxx.doc_rag_system.mapper;

import cn.xxx.doc_rag_system.dto.QaRecordVO;
import cn.xxx.doc_rag_system.entity.QaRecord;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * qa_record 问答记录表 Mapper。
 * 查询统一走 findRecords：studentId 为空即教师/管理员全量（API-17），非空即学生本人（API-16，BR-记录-01）。
 */
@Mapper
public interface QaRecordMapper {

    @Insert("INSERT INTO qa_record(student_id, question, answer_type, answer) "
            + "VALUES(#{studentId}, #{question}, #{answerType}, #{answer})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(QaRecord record);

    @Select("SELECT id, student_id, question, answer_type, answer, created_at "
            + "FROM qa_record WHERE id = #{id}")
    QaRecord findById(Long id);

    @Select("SELECT COUNT(*) FROM qa_record")
    long countAll();

    /**
     * 记录查询（API-16/17）：关键词命中问题或答案、类型、提问时间段（from 当日 00:00 至 to 次日 00:00 前）。
     * LEFT JOIN feedback 一次带出反馈信息，避免 N+1 查询。
     */
    @Select("""
            <script>
            SELECT r.id, r.student_id, u.name AS student_name, r.question, r.answer_type, r.answer,
                   r.created_at, f.type AS fb_type, f.comment AS fb_comment, f.created_at AS fb_created_at
            FROM qa_record r
            JOIN `user` u ON r.student_id = u.id
            LEFT JOIN feedback f ON f.qa_record_id = r.id
            <where>
              <if test="studentId != null"> AND r.student_id = #{studentId}</if>
              <if test="keyword != null and keyword != ''">
                AND (r.question LIKE CONCAT('%', #{keyword}, '%')
                     OR r.answer LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="type != null and type != ''"> AND r.answer_type = #{type}</if>
              <if test="from != null"> AND r.created_at &gt;= #{from}</if>
              <if test="to != null"> AND r.created_at &lt; DATE_ADD(#{to}, INTERVAL 1 DAY)</if>
            </where>
            ORDER BY r.created_at DESC
            </script>
            """)
    List<QaRecordVO> findRecords(@Param("studentId") Long studentId,
                                 @Param("keyword") String keyword,
                                 @Param("type") String type,
                                 @Param("from") LocalDate from,
                                 @Param("to") LocalDate to);
}
