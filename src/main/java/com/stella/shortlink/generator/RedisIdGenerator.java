package com.stella.shortlink.generator;

import com.stella.shortlink.common.BusinessException;
import com.stella.shortlink.common.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** 基于 Redis INCR 的发号器。 */
@Component
@RequiredArgsConstructor
public class RedisIdGenerator {

    private static final String SEQUENCE_KEY = "shortlink:id:seq";

    private final StringRedisTemplate redisTemplate;

    public long nextId() {
        Long id = redisTemplate.opsForValue().increment(SEQUENCE_KEY);
        if (id == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "发号失败");
        }
        return id;
    }
}
