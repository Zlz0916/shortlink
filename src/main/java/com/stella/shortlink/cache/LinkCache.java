package com.stella.shortlink.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stella.shortlink.config.ShortLinkProperties;
import com.stella.shortlink.model.entity.ShortLinkEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/** 短链缓存（Redis）。 */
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

    /** 删除缓存（本项目暂未使用，留作「更新/删除后失效」的标准做法）。 */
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
