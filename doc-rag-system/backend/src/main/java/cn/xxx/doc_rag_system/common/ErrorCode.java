package cn.xxx.doc_rag_system.common;

/**
 * 错误码与 HTTP 状态映射，逐项对应《系统设计说明书》第 6.4 节错误码表。
 * A0300（参数校验失败）与 S0002（服务器内部错误）为实现期补充，文档变更记录同步说明。
 */
public enum ErrorCode {

    OK("OK", 200, "成功"),

    /** 未登录访问受保护接口（BR-账号-01） */
    NOT_LOGGED_IN("A0001", 401, "请先登录"),
    /** 角色不符或越权访问他人数据 */
    FORBIDDEN("A0002", 403, "没有权限执行该操作"),
    /** 表单字段缺失或格式不符（注册/提交等） */
    PARAM_INVALID("A0300", 400, "参数不合法"),
    /** 注册重名 */
    USERNAME_EXISTS("A0301", 400, "用户名已存在，请重新输入"),
    /** 登录失败统一提示，不区分用户名/密码哪个错 */
    LOGIN_FAILED("A0302", 400, "用户名或密码错误"),

    // ---------------- M2 文档管理错误码（设计书 6.4 B01xx） ----------------
    /** 上传/重传未填标题 */
    DOC_TITLE_REQUIRED("B0101", 400, "文档标题为必填项"),
    /** 非 .docx/.md/.pptx（BR-文档-09 白名单） */
    DOC_FORMAT_INVALID("B0102", 400, "不支持的文件格式：仅支持 .docx/.md/.pptx"),
    /** > 20MB（BR-文档-09） */
    DOC_SIZE_EXCEEDED("B0103", 400, "文件超过大小上限：单份不能超过 20MB"),
    /** 非草稿状态提交（BR-文档-05） */
    DOC_DUPLICATE_SUBMIT("B0104", 400, "不能重复提交审核：仅草稿状态的文档可提交"),
    /** 如对草稿下架、状态不符的操作 */
    DOC_STATUS_INVALID("B0105", 400, "当前状态不允许该操作"),
    /** 管理员自审（BR-文档-03） */
    DOC_SELF_REVIEW("B0106", 403, "不能审核本人上传的文档"),
    /** 驳回原因为空（BR-文档-04） */
    REJECT_REASON_REQUIRED("B0107", 400, "驳回原因必填，请填写原因"),
    /** 并发审核/操作，条件更新未命中（BR-文档-06/ADR-05） */
    DOC_ALREADY_PROCESSED("B0108", 409, "该文档已被处理，请刷新列表后查看最新状态"),

    // ---------------- M3 记录与反馈错误码（设计书 6.4 B02xx/B03xx/B04xx） ----------------
    /** 空提问（BR-问答-01） */
    QUESTION_REQUIRED("B0201", 400, "问题不能为空，请输入要提问的内容"),
    /** 未选有用/没用（BR-反馈-01） */
    FEEDBACK_TYPE_REQUIRED("B0301", 400, "请先选择反馈类型：有用或没用"),
    /** 同一问答重复反馈（ADR-04，唯一约束 uk_feedback_record 兜底） */
    FEEDBACK_DUPLICATE("B0302", 409, "该回答已提交过反馈，同一问答限提交一条"),
    /** 非待复核状态再次复核（M3 实现期补充，文档变更记录同步说明） */
    FEEDBACK_ALREADY_REVIEWED("B0303", 409, "该反馈已复核过，请刷新列表后查看最新状态"),
    /** 学生越权：仅本人记录可反馈/查看（BR-记录-01） */
    RECORD_NOT_OWN("B0401", 403, "仅本人问答记录可反馈或查看"),

    /** 服务器内部错误（兜底） */
    INTERNAL_ERROR("S0002", 500, "服务器开小差了，请稍后重试");

    private final String code;
    private final int httpStatus;
    private final String defaultMessage;

    ErrorCode(String code, int httpStatus, String defaultMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public String getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
