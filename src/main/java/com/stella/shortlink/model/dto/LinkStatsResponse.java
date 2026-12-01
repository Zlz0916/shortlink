package com.stella.shortlink.model.dto;

/**
 * 访问统计。
 *
 * @param code       短码
 * @param visitCount 总访问次数
 */
public record LinkStatsResponse(
        String code,
        long visitCount
) {
}
