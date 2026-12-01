package com.stella.shortlink.common;

import lombok.Getter;

/**
 * 业务异常。
 *
 * <p>为什么不用 RuntimeException？因为全局异常处理器要区分「可预期的业务失败」
 * 和「真正的程序 bug」：前者给用户看提示，后者记日志 + 报警。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
