package com.stella.shortlink.model.dto;

/**
 * 批量生成时单条链接的处理结果。
 *
 * <p>成功时 {@code code/shortUrl} 有值、{@code error} 为 null；
 * 失败时相反。这样调用方能精确知道哪几条没成功、为什么。
 */
public record BatchItemResult(
        String originalUrl,
        String code,
        String shortUrl,
        String error
) {
}
