package com.stella.shortlink.model.dto;

import java.time.LocalDateTime;

/** 短链详情。 */
public record LinkInfoResponse(
        String code,
        String originalUrl,
        long visitCount,
        int status,
        LocalDateTime expireTime,
        LocalDateTime createTime
) {
}
