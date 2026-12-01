package com.stella.shortlink.model.dto;

import java.time.LocalDateTime;

/**
 * 生成短链的响应。
 *
 * @param code         短码，如 "aB3xK9"
 * @param shortUrl     完整短链接，如 "http://localhost:8080/aB3xK9"
 * @param originalUrl  原始长链接
 * @param expireTime   过期时间，null 表示永久
 */
public record CreateLinkResponse(
        String code,
        String shortUrl,
        String originalUrl,
        LocalDateTime expireTime
) {
}
