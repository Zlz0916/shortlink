package com.stella.shortlink.model.dto;

/** 批量生成时单条链接的处理结果。 */
public record BatchItemResult(
        String originalUrl,
        String code,
        String shortUrl,
        String error
) {
}
