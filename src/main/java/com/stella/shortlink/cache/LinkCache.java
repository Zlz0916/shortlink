package com.stella.shortlink.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stella.shortlink.config.ShortLinkProperties;
import com.stella.shortlink.model.entity.ShortLinkEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 短链缓存（Redis）。
 *
 * <p>三个设计点：
 * <ol>
 *   <li><b>为什么是 Redis 不是本地 Map？</b>本地缓存只属于单个实例，
 *       部署两台机器时，A 机器生成的短链在 B 机器上查不到。
 *       Redis 是外部共享存储，天然支持多实例。</li>
 *   <li><b>空值标记</b>：用一个特殊字符串 {@code __NULL__} 表示「这个短码不存在」，
 *       TTL 只给 60 秒（正常数据 600 秒），防止「先缓存了不存在、后来真的创建了」的误伤。</li>
 *   <li><b>降级</b>：Redis 挂掉时不能让整个服务不可用。
 *       读失败按「未命中」处理，继续查数据库；写失败只记日志。</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LinkCache {

    /** 表示「缓存里明确记录：这个短码不存在」 */
    public static final Object NULL_MARKER = new Object();

    private static final String KEY_PREFIX = "shortlink:code:";
    private static final String NULL_VALUE = "__NULL__";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final ShortLinkProperties properties;

    /**
     * @return 命中返回实体；命中空值标记返回 {@link #NULL_MARKER}；未命中返回 null
     */
    public Object get(String code) {
        try {
            String json = redisTemplate.opsForValue().get(key(code));
            if (json == null) {
                return null;
            }
            if (NULL_VALUE.equals(json)) {
                return NULL_MARKER;
            }
            return objectMapper.readValue(json, ShortLinkEntity.class);
        } catch (Exception e) {
            // 缓存故障不能影响主流程：降级为「未命中」，继续走数据库
            log.warn("Redis 读取失败，降级查库 code={} reason={}", code, e.getMessage());
            return null;
        }
    }

    public void put(String code, ShortLinkEntity entity) {
        try {
            String json = objectMapper.writeValueAsString(entity);
            redisTemplate.opsForValue().set(key(code), json,
                    properties.getCache().getTtlSeconds(), TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("Redis 写入失败 code={} reason={}", code, e.getMessage());
        }
    }

    public void putNull(String code) {
        try {
            redisTemplate.opsForValue().set(key(code), NULL_VALUE,
                    properties.getCache().getEmptyTtlSeconds(), TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("Redis 写入空值标记失败 code={} reason={}", code, e.getMessage());
        }
    }

    /**
     * 删除缓存（本项目暂未使用，留作「更新/删除后失效」的标准做法）。
     */
    public void evict(String code) {
        try {
            redisTemplate.delete(key(code));
        } catch (Exception e) {
            log.warn("Redis 删除失败 code={} reason={}", code, e.getMessage());
        }
    }

    private String key(String code) {
        return KEY_PREFIX + code;
    }
}
