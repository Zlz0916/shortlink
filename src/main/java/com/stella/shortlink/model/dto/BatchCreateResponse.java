package com.stella.shortlink.model.dto;

import java.util.List;

/** 批量生成的结果汇总。 */
public record BatchCreateResponse(
        String group,
        int total,
        int success,
        int failed,
        List<BatchItemResult> items
) {
}
