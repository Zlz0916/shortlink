package com.stella.shortlink.cache;

import com.stella.shortlink.config.ShortLinkProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于 Redis 位图的布隆过滤器。
 *
 * <p>用来在「查缓存、查数据库」之前先挡掉一定不存在的短码：
 * 随机生成十万个无效短码时，缓存全都不命中，请求会直接打到 MySQL。
 */
@Slf4j
@Component
public class ShortLinkBloomFilter {

    private static final String KEY = "shortlink:bloom";

    /** 批量写入位图的 Lua：一次网络往返完成 k 次 SETBIT */
    private static final DefaultRedisScript<Long> ADD_SCRIPT = new DefaultRedisScript<>(
            "local key = KEYS[1] " +
                    "for i = 1, #ARGV do redis.call('SETBIT', key, ARGV[i], 1) end " +
                    "return 1",
            Long.class);

    /** 判断是否可能存在：k 个位任意一个为 0 就说明一定不存在 */
    private static final DefaultRedisScript<Long> CHECK_SCRIPT = new DefaultRedisScript<>(
            "local key = KEYS[1] " +
                    "for i = 1, #ARGV do " +
                    "  if redis.call('GETBIT', key, ARGV[i]) == 0 then return 0 end " +
                    "end " +
                    "return 1",
            Long.class);

    private final StringRedisTemplate redisTemplate;
    private final long bits;
    private final int hashes;

    public ShortLinkBloomFilter(StringRedisTemplate redisTemplate, ShortLinkProperties properties) {
        this.redisTemplate = redisTemplate;
        this.bits = properties.getBloom().getBits();
        this.hashes = properties.getBloom().getHashes();
    }

    /**
     * 写入一个短码。短码生成时必须调用，否则会被误判为「不存在」。
     */
    public void add(String code) {
        try {
            redisTemplate.execute(ADD_SCRIPT, List.of(KEY), (Object[]) positions(code));
        } catch (Exception e) {
            log.warn("布隆过滤器写入失败 code={} reason={}", code, e.getMessage());
        }
    }

    /**
     * @return false 表示<b>一定不存在</b>；true 表示可能存在（有误判率）
     */
    public boolean mightContain(String code) {
        try {
            Long hit = redisTemplate.execute(CHECK_SCRIPT, List.of(KEY), (Object[]) positions(code));
            return hit != null && hit == 1L;
        } catch (Exception e) {
            // 过滤器不可用时放行，宁可多查一次库，也不能误杀真实短链
            log.warn("布隆过滤器读取失败，放行 code={} reason={}", code, e.getMessage());
            return true;
        }
    }

    /**
     * 用「双哈希」生成 k 个位置：h1 + i * h2，避免写 k 个哈希函数。
     */
    private String[] positions(String code) {
        byte[] data = code.getBytes(StandardCharsets.UTF_8);
        long h1 = fnv1a64(data, 0xcbf29ce484222325L);
        long h2 = fnv1a64(data, 0x84222325cbf29ce4L);
        List<String> result = new ArrayList<>(hashes);
        for (int i = 0; i < hashes; i++) {
            long position = Math.floorMod(h1 + (long) i * h2, bits);
            result.add(Long.toString(position));
        }
        return result.toArray(new String[0]);
    }

    private long fnv1a64(byte[] data, long basis) {
        long hash = basis;
        for (byte b : data) {
            hash ^= (b & 0xff);
            hash *= 0x100000001b3L;
        }
        return hash;
    }
}
