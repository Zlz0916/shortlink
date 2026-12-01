package com.stella.shortlink.model.dto;

import java.util.List;

/**
 * 分组统计报表。
 *
 * @param group       分组名
 * @param linkCount   该分组下短链数量
 * @param totalVisits 该分组累计访问次数（含内存中尚未落库的部分）
 * @param topLinks    访问量 Top5
 */
public record GroupStatsResponse(
        String group,
        long linkCount,
        long totalVisits,
        List<GroupLinkItem> topLinks
) {
}
