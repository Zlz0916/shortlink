package com.stella.shortlink.model.dto;

/** 访问统计。 */
public record LinkStatsResponse(
        String code,
        long visitCount
) {
}
