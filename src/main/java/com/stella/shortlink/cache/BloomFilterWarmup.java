package com.stella.shortlink.cache;

import com.stella.shortlink.mapper.ShortLinkMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动时把库里已有的短码灌入布隆过滤器。
 *
 * <p>布隆过滤器存在 Redis 中，一旦 Redis 数据丢失，过滤器会认为所有短码都不存在，
 * 导致真实短链也返回 404。启动预热就是为了消除这种误杀。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BloomFilterWarmup {

    private final ShortLinkMapper shortLinkMapper;
    private final ShortLinkBloomFilter bloomFilter;

    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        try {
            List<String> codes = shortLinkMapper.selectAllCodes();
            codes.forEach(bloomFilter::add);
            log.info("布隆过滤器预热完成，共加载 {} 个短码", codes.size());
        } catch (Exception e) {
            log.error("布隆过滤器预热失败，将退回「全部放行」策略", e);
        }
    }
}
