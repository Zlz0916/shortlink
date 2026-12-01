package com.stella.shortlink.service;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * 访问计数器（内存）。
 *
 * <p>为什么不在跳转时直接 UPDATE 数据库？
 * 短链是「一写多读」的场景，每次跳转都写库会产生行锁竞争，
 * QPS 上去后数据库先扛不住。这里先在内存累加，再由定时任务批量刷。
 *
 * <p>为什么用 {@link LongAdder} 而不是 {@code AtomicLong}？
 * LongAdder 内部把计数分散到多个 Cell，高并发下 CAS 竞争更少，
 * 代价是 {@code sum()} 只能拿到「近似值」——对访问计数来说完全可以接受。
 */
@Component
public class LinkVisitCounter {

    private final ConcurrentHashMap<String, LongAdder> counters = new ConcurrentHashMap<>();

    public void increment(String code) {
        counters.computeIfAbsent(code, key -> new LongAdder()).increment();
    }

    /**
     * 查询某个短码尚未落库的增量。
     */
    public long pending(String code) {
        LongAdder adder = counters.get(code);
        return adder == null ? 0L : adder.sum();
    }

    /**
     * 取出并清零所有增量（定时任务调用）。
     */
    public Map<String, Long> drain() {
        Map<String, Long> snapshot = new HashMap<>();
        counters.forEach((code, adder) -> {
            long delta = adder.sumThenReset();
            if (delta > 0) {
                snapshot.put(code, delta);
            }
        });
        return snapshot;
    }

    /**
     * 落库失败时把增量加回去，避免丢计数。
     */
    public void addBack(String code, long delta) {
        counters.computeIfAbsent(code, key -> new LongAdder()).add(delta);
    }
}
