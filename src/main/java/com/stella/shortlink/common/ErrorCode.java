package com.stella.shortlink.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 业务错误码。
 *
 * <p>为什么错误码要带 HTTP 状态？因为同一个异常在「JSON 接口」和「浏览器跳转」两种场景下
 * 需要不同的响应：接口返回 {"code":40401}，跳转要真的回 404。
 */
@Getter
public enum ErrorCode {

    INVALID_URL(40001, "URL 不合法", HttpStatus.BAD_REQUEST),
    LINK_NOT_FOUND(40401, "短链不存在", HttpStatus.NOT_FOUND),
    GROUP_NOT_FOUND(40402, "分组不存在", HttpStatus.NOT_FOUND),
    GROUP_NAME_INVALID(40002, "分组名只能包含中文、字母、数字、下划线和短横线", HttpStatus.BAD_REQUEST),
    LINK_EXPIRED(41001, "短链已过期", HttpStatus.GONE),
    LINK_DISABLED(41002, "短链已被禁用", HttpStatus.GONE),
    SYSTEM_ERROR(50000, "系统繁忙，请稍后再试", HttpStatus.INTERNAL_SERVER_ERROR);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }
}
