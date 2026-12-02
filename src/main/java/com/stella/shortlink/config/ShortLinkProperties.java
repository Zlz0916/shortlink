package com.stella.shortlink.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 业务配置，对应 application.yml 里的 {@code shortlink.*}。 */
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

    private Bloom bloom = new Bloom();

    @Data
    public static class Bloom {
        /** 位图大小，必须是 2 的幂。2^24 ≈ 1677 万位（2 MB），可容纳百万级短码 */
        private long bits = 1L << 24;

        /** 哈希次数 k，越大误判率越低但耗时越高。7 次在百万级下误判率约 0.8% */
        private int hashes = 7;
    }

    @Data
    public static class Cache {
        /** 正常数据缓存时间（秒） */
        private int ttlSeconds = 600;

        /** 空值标记缓存时间（秒），必须比 ttlSeconds 小 */
        private int emptyTtlSeconds = 60;
    }
}
