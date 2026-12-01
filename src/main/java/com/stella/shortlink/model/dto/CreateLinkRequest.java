package com.stella.shortlink.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * 生成短链的请求体。
 *
 * <p>用 record 而不是 class：不可变、自动生成 getter/equals，天然适合做请求参数。
 * 校验注解由 {@code @Valid} 触发，失败会被全局异常处理器接住。
 *
 * @param originalUrl 原始长链接，必填
 * @param expireDays  有效期（天），不传则用配置里的默认值；0 表示永久
 */
public record CreateLinkRequest(
        @NotBlank(message = "不能为空")
        String originalUrl,

        @Min(value = 0, message = "不能小于 0")
        @Max(value = 3650, message = "不能超过 3650 天")
        Integer expireDays
) {
}
