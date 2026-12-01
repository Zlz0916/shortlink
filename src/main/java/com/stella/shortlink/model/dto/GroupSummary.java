package com.stella.shortlink.model.dto;

import lombok.Data;

/** 分组汇总（Mapper 直接映射出来的行）。 */
@Data
public class GroupSummary {

    private String groupName;

    private Long linkCount;

    private Long totalVisits;
}
