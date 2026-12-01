package com.stella.shortlink.model.dto;

import lombok.Data;

/**
 * 分组汇总（Mapper 直接映射出来的行）。
 *
 * <p>字段名要和 SQL 里的列名对应：SQL 用 {@code group_name / link_count / total_visits}，
 * 靠 {@code map-underscore-to-camel-case: true} 自动转驼峰。
 */
@Data
public class GroupSummary {

    private String groupName;

    private Long linkCount;

    private Long totalVisits;
}
