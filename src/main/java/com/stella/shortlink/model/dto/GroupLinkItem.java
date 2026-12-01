package com.stella.shortlink.model.dto;

/**
 * 分组下的单条链接统计。
 */
public record GroupLinkItem(
        String code,
        String originalUrl,
        long visitCount
) {
}
