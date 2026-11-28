package cn.xxx.doc_rag_system.mapper;

import cn.xxx.doc_rag_system.entity.AuditLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;

/**
 * audit_log 审计日志表 Mapper（BR-文档-08：关键操作统一留痕）。
 */
@Mapper
public interface AuditLogMapper {

    @Insert("INSERT INTO audit_log(operator_id, action, target_type, target_id, detail) "
            + "VALUES(#{operatorId}, #{action}, #{targetType}, #{targetId}, #{detail})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AuditLog log);
}
