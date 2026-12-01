package com.stella.shortlink.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 业务配置，对应 application.yml 里的 {@code shortlink.*}。
 *
 * <p>用 {@code @ConfigurationProperties} 而不是满屏 {@code @Value}：
 * 前者有类型校验、有 IDE 提示、还能按前缀分组。
 */
@Data
@ConfigurationProperties(prefix = "shortlink")
public class ShortLinkProperties {

    /** 短链域名，生成短链接时拼接，如 http://localhost:8080 */
    private String domain = "http://localhost:8080";

    /** 默认有效期（天），0 表示永久 */
    private int defaultExpireDays = 30;

    /** 访问计数刷库间隔（毫秒） */
    private long flushIntervalMs = 10000;

    /** 短码最大长度，超过则认为不是短码 */
    private int maxCodeLength = 10;

    private Cache cache = new Cache();

    @Data
    public static class Cache {
        /** 正常数据缓存时间（秒） */
        private int ttlSeconds = 600;

        /** 空值标记缓存时间（秒），必须比 ttlSeconds 小 */
        private int emptyTtlSeconds = 60;
    }
}
