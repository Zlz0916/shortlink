package com.stella.shortlink.service;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/** 访问计数器（内存）。 */
@Component
public class LinkVisitCounter {

    private final ConcurrentHashMap<String, LongAdder> counters = new ConcurrentHashMap<>();

    public void increment(String code) {
        counters.computeIfAbsent(code, key -> new LongAdder()).increment();
    }

    /** 查询某个短码尚未落库的增量。 */
    public long pending(String code) {
        LongAdder adder = counters.get(code);
        return adder == null ? 0L : adder.sum();
    }

    /** 取出并清零所有增量（定时任务调用）。 */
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

    /** 落库失败时把增量加回去，避免丢计数。 */
    public void addBack(String code, long delta) {
        counters.computeIfAbsent(code, key -> new LongAdder()).add(delta);
    }
}
