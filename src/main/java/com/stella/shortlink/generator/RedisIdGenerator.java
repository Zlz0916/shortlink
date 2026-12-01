package com.stella.shortlink.generator;

import com.stella.shortlink.common.BusinessException;
import com.stella.shortlink.common.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 基于 Redis INCR 的发号器。
 *
 * <p><b>为什么不用雪花算法？</b>
 * 雪花生成的是 64 位大数（时间戳左移 22 位），Base62 编码后要 <b>10 位</b>，
 * 对短链来说太长了（实测：60 个短码全是 10 位）。
 * 短链的核心诉求是「短」，所以改用自增序列：号码从 1 开始，位数少。
 *
 * <p><b>为什么用 Redis INCR 而不是数据库自增？</b>
 * 数据库自增要「先插入再回写短码」，多一条 SQL；而且分库后会冲突。
 * Redis 的 INCR 是原子的，天然全局唯一，一次网络往返就能拿到号。
 *
 * <p><b>它有什么缺点？</b>
 * 依赖 Redis：Redis 挂了就无法生成新短链（但已存在的短链仍能正常跳转，
 * 因为读路径会降级查数据库）。另外单次 INCR 是一次网络调用，
 * 如果「创建短链」的 QPS 很高，应改成<b>号段模式</b>（一次取 1000 个号，本地用完再取）。
 */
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
