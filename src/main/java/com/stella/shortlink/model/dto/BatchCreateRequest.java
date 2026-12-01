package com.stella.shortlink.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 批量生成短链的请求。 */
public record BatchCreateRequest(
        @NotEmpty(message = "不能为空")
        @Size(max = 100, message = "单次最多 100 条")
        @Valid
        List<@NotBlank(message = "URL 不能为空") String> urls,

        @Size(max = 64, message = "不能超过 64 个字符")
        String group,

        @Min(value = 0, message = "不能小于 0")
        @Max(value = 3650, message = "不能超过 3650 天")
        Integer expireDays
) {
}
