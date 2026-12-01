package com.stella.shortlink.model.dto;

import java.util.List;

/** 分组统计报表。 */
public record GroupStatsResponse(
        String group,
        long linkCount,
        long totalVisits,
        List<GroupLinkItem> topLinks
) {
}
