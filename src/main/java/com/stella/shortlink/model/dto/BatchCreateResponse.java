package com.stella.shortlink.model.dto;

import java.util.List;

/**
 * 批量生成的结果汇总。
 *
 * <p>设计取舍：采用<b>部分成功</b>而不是「一条失败全批回滚」。
 * 理由：批量导入场景里，用户更希望「99 条成功 1 条失败」并知道哪条错了，
 * 而不是全部重来。这也是大多数导入接口的做法。
 */
public record BatchCreateResponse(
        String group,
        int total,
        int success,
        int failed,
        List<BatchItemResult> items
) {
}
