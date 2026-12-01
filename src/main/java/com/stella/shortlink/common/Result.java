package com.stella.shortlink.common;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 统一返回结构。
 *
 * <p>为什么不直接返回对象？前端需要一个稳定的外壳判断成功失败：
 * code=0 表示成功，非 0 表示业务失败，message 可直接展示。
 */
@Data
@AllArgsConstructor
public class Result<T> {

    private int code;
    private String message;
    private T data;

    public static <T> Result<T> ok(T data) {
        return new Result<>(0, "ok", data);
    }

    public static <T> Result<T> fail(ErrorCode errorCode) {
        return new Result<>(errorCode.getCode(), errorCode.getMessage(), null);
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }
}
