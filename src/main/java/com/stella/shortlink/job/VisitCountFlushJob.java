package com.stella.shortlink.job;

import com.stella.shortlink.mapper.ShortLinkMapper;
import com.stella.shortlink.service.LinkVisitCounter;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 把内存里的访问计数批量刷回数据库。
 *
 * <p>每 10 秒刷一次，而不是每次访问都写库——这就是「批量写」换取吞吐。
 * 代价是服务若被强杀（kill -9），最后 10 秒的计数会丢；
 * 正常关闭时 {@link #flushOnShutdown()} 会兜底刷一次。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VisitCountFlushJob {

    private final LinkVisitCounter visitCounter;
    private final ShortLinkMapper shortLinkMapper;

    @Scheduled(fixedDelayString = "${shortlink.flush-interval-ms:10000}")
    public void flush() {
        Map<String, Long> snapshot = visitCounter.drain();
        if (snapshot.isEmpty()) {
            return;
        }
        snapshot.forEach((code, delta) -> {
            try {
                shortLinkMapper.increaseVisitCount(code, delta);
            } catch (Exception e) {
                // 刷库失败不能丢数据：加回内存，下一轮重试
                log.error("访问计数落库失败 code={} delta={}", code, delta, e);
                visitCounter.addBack(code, delta);
            }
        });
        log.debug("访问计数已落库，共 {} 个短码", snapshot.size());
    }

    @PreDestroy
    public void flushOnShutdown() {
        try {
            flush();
            log.info("关闭前最后一次访问计数落库完成");
        } catch (Exception e) {
            log.warn("关闭前刷计数失败，可能丢失少量统计数据", e);
        }
    }
}
