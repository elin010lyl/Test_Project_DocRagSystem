package cn.xxx.doc_rag_system.common;

/**
 * 业务异常：Service 层抛出，由 GlobalExceptionHandler 统一转为 Result JSON。
 */
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getDefaultMessage());
        this.errorCode = errorCode;
    }

    /** 用自定义文案覆盖默认提示（如具体的字段校验错误） */
    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
