package com.stella.shortlink.model.dto;

import java.time.LocalDateTime;

/** 生成短链的响应。 */
public record CreateLinkResponse(
        String code,
        String shortUrl,
        String originalUrl,
        LocalDateTime expireTime
) {
}
