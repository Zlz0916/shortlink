package com.stella.shortlink.model.dto;

import java.time.LocalDateTime;

/**
 * 短链详情。
 *
 * @param visitCount 累计访问次数（数据库值 + 内存中尚未落库的值）
 */
public record LinkInfoResponse(
        String code,
        String originalUrl,
        long visitCount,
        int status,
        LocalDateTime expireTime,
        LocalDateTime createTime
) {
}
