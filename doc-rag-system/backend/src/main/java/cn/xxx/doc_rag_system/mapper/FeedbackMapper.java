package cn.xxx.doc_rag_system.mapper;

import cn.xxx.doc_rag_system.dto.FeedbackVO;
import cn.xxx.doc_rag_system.entity.Feedback;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * feedback 反馈表 Mapper。
 * uk_feedback_record（qa_record_id 唯一）数据库层兜底"同一问答限一条"（ADR-04）；
 * 复核为条件更新（仅 pending 可复核，ADR-05 同款防并发），返回影响行数。
 */
@Mapper
public interface FeedbackMapper {

    @Insert("INSERT INTO feedback(qa_record_id, student_id, type, comment) "
            + "VALUES(#{qaRecordId}, #{studentId}, #{type}, #{comment})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Feedback feedback);

    /** 重复提交校验用（B0302 前置检查） */
    @Select("SELECT id, qa_record_id, student_id, type, comment, created_at, review_status, "
            + "reviewed_by, reviewed_at FROM feedback WHERE qa_record_id = #{qaRecordId}")
    Feedback findByRecordId(Long qaRecordId);

    String VO_COLUMNS = """
            f.id, f.qa_record_id, f.student_id, s.name AS student_name, q.question,
            f.type, f.comment, f.created_at, f.review_status, r.name AS reviewer_name, f.reviewed_at
            """;

    String VO_JOINS = """
            FROM feedback f
            JOIN `user` s ON f.student_id = s.id
            JOIN qa_record q ON f.qa_record_id = q.id
            LEFT JOIN `user` r ON f.reviewed_by = r.id
            """;

    /** API-18 提交后 / API-20 复核后的回读（含关联问答摘要与复核人） */
    @Select("SELECT " + VO_COLUMNS + " " + VO_JOINS + " WHERE f.id = #{id}")
    FeedbackVO findVOById(Long id);

    /** API-19 反馈列表（教师只读/管理员，含复核状态与复核人） */
    @Select("SELECT " + VO_COLUMNS + " " + VO_JOINS + " ORDER BY f.created_at DESC")
    List<FeedbackVO> findAll();

    /** ST 复核：pending → confirmed/ignored（非待复核未命中 → B0303） */
    @Update("UPDATE feedback SET review_status = #{result}, reviewed_by = #{reviewerId}, "
            + "reviewed_at = NOW() WHERE id = #{id} AND review_status = 'pending'")
    int review(@Param("id") Long id, @Param("result") String result, @Param("reviewerId") Long reviewerId);
}
