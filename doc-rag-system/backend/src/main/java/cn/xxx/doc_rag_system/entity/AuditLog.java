package cn.xxx.doc_rag_system.entity;

import java.time.LocalDateTime;

/**
 * audit_log 审计日志表实体，字段对齐 doc_rag_system.sql 第 7 节。
 * action 取值对齐表注释：提交审核/审核通过/审核驳回/下架/重新上架/逻辑删除/重试解析…
 */
public class AuditLog {

    private Long id;
    private Long operatorId;
    private String action;
    private String targetType;
    private Long targetId;
    private String detail;
    private LocalDateTime createdAt;

    public AuditLog() {
    }

    public AuditLog(Long operatorId, String action, String targetType, Long targetId, String detail) {
        this.operatorId = operatorId;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.detail = detail;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
