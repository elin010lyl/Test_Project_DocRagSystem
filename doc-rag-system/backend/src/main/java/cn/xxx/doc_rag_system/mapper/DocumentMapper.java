package cn.xxx.doc_rag_system.mapper;

import cn.xxx.doc_rag_system.dto.DocumentVO;
import cn.xxx.doc_rag_system.entity.Document;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * document 文档表 Mapper。
 * 所有状态变更均为条件更新（ADR-05）：WHERE 带前置状态 + deleted=0，
 * 返回影响行数，0 即视为并发冲突/状态不符，杜绝"先查后改"竞态（设计书 7.4）。
 */
@Mapper
public interface DocumentMapper {

    String VO_COLUMNS = """
            d.id, d.title, d.file_name, d.file_path, d.file_format, d.file_size,
            d.uploader_id, d.status, d.deleted, d.reject_reason, d.fail_reason, d.excerpt,
            d.created_at, d.submitted_at, d.published_at, u.name AS uploader_name
            """;

    @Insert("""
            INSERT INTO document(title, file_name, file_path, file_format, file_size, uploader_id, status)
            VALUES(#{title}, #{fileName}, #{filePath}, #{fileFormat}, #{fileSize}, #{uploaderId}, #{status})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Document doc);

    @Select("SELECT id, title, file_name, file_path, file_format, file_size, uploader_id, status, "
            + "deleted, reject_reason, fail_reason, excerpt, created_at, submitted_at, published_at "
            + "FROM document WHERE id = #{id}")
    Document findById(Long id);

    /** 状态变更后的回读（附上传人姓名，作为接口出参） */
    @Select("SELECT " + VO_COLUMNS + " FROM document d JOIN `user` u ON d.uploader_id = u.id "
            + "WHERE d.id = #{id}")
    DocumentVO findVOById(Long id);

    /** API-04 本人文档列表（含已删除，页面据 deleted 标记展示） */
    @Select("SELECT " + VO_COLUMNS + " FROM document d JOIN `user` u ON d.uploader_id = u.id "
            + "WHERE d.uploader_id = #{uploaderId} ORDER BY d.created_at DESC")
    List<DocumentVO> findByUploader(Long uploaderId);

    /** API-10 全部文档（管理员） */
    @Select("SELECT " + VO_COLUMNS + " FROM document d JOIN `user` u ON d.uploader_id = u.id "
            + "ORDER BY d.created_at DESC")
    List<DocumentVO> findAll();

    /** API-08 待审核列表（deleted=0，按提交时间倒序，与原型一致） */
    @Select("SELECT " + VO_COLUMNS + " FROM document d JOIN `user` u ON d.uploader_id = u.id "
            + "WHERE d.status = 'pending' AND d.deleted = 0 ORDER BY d.submitted_at DESC")
    List<DocumentVO> findPending();

    /** ST-01 提交审核：draft → pending（非草稿未命中 → B0104） */
    @Update("UPDATE document SET status = 'pending', submitted_at = NOW() "
            + "WHERE id = #{id} AND status = 'draft' AND deleted = 0")
    int submit(Long id);

    /** ST-06 修改重传：rejected → pending，新版本覆盖标题与文件元数据（reject_reason 保留可查） */
    @Update("UPDATE document SET title = #{title}, file_name = #{fileName}, file_path = #{filePath}, "
            + "file_format = #{fileFormat}, file_size = #{fileSize}, status = 'pending', submitted_at = NOW() "
            + "WHERE id = #{id} AND status = 'rejected' AND deleted = 0")
    int resubmit(Document doc);

    /** ST-02 审核通过：pending → parsing（M2 终态，异步解析留 M4；并发未命中 → B0108） */
    @Update("UPDATE document SET status = 'parsing' "
            + "WHERE id = #{id} AND status = 'pending' AND deleted = 0")
    int approve(Long id);

    /** ST-03 审核驳回：pending → rejected + 原因（并发未命中 → B0108） */
    @Update("UPDATE document SET status = 'rejected', reject_reason = #{reason} "
            + "WHERE id = #{id} AND status = 'pending' AND deleted = 0")
    int reject(Long id, String reason);

    /** ST 下架：published → offline（状态不符 → B0105） */
    @Update("UPDATE document SET status = 'offline' "
            + "WHERE id = #{id} AND status = 'published' AND deleted = 0")
    int offline(Long id);

    /** ST-07 重新上架：offline → parsing（成功后恢复已发布，M4） */
    @Update("UPDATE document SET status = 'parsing' "
            + "WHERE id = #{id} AND status = 'offline' AND deleted = 0")
    int republish(Long id);

    /** ST-08 重试解析：parse_failed → parsing，清空失败原因 */
    @Update("UPDATE document SET status = 'parsing', fail_reason = NULL "
            + "WHERE id = #{id} AND status = 'parse_failed' AND deleted = 0")
    int retryParse(Long id);

    /** ST-09 逻辑删除：deleted=0 → 1（任意未删除态；已删除再操作未命中 → B0105） */
    @Update("UPDATE document SET deleted = 1 WHERE id = #{id} AND deleted = 0")
    int markDeleted(Long id);

    // ---------------- M4 解析状态迁移（ST-04/ST-05，仅系统异步解析调用） ----------------

    /** 按状态查文档（启动时恢复中断的解析任务） */
    @Select("SELECT id, title, file_name, file_path, file_format, file_size, uploader_id, status, "
            + "deleted, reject_reason, fail_reason, excerpt, created_at, submitted_at, published_at "
            + "FROM document WHERE status = #{status} AND deleted = 0")
    List<Document> findByStatus(String status);

    /** ST-04 解析成功：parsing → published（条件更新兜底并发：与删除/重复触发互斥） */
    @Update("UPDATE document SET status = 'published', published_at = NOW(), "
            + "excerpt = #{excerpt}, fail_reason = NULL "
            + "WHERE id = #{id} AND status = 'parsing' AND deleted = 0")
    int markPublished(Long id, String excerpt);

    /** ST-05 解析失败：parsing → parse_failed + 原因（条件更新防覆盖并发删除） */
    @Update("UPDATE document SET status = 'parse_failed', fail_reason = #{reason} "
            + "WHERE id = #{id} AND status = 'parsing' AND deleted = 0")
    int markParseFailed(Long id, String reason);
}
