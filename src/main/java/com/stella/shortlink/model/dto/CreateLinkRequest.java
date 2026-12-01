package com.stella.shortlink.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/** 生成短链的请求体。 */
public record CreateLinkRequest(
        @NotBlank(message = "不能为空")
        String originalUrl,

        @Min(value = 0, message = "不能小于 0")
        @Max(value = 3650, message = "不能超过 3650 天")
        Integer expireDays
) {
}
