package io.github.tejasgta.loglens.ingest.ratelimit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sliding-window limiter for local runs and tests (no Redis dependency).
 * Production uses {@link RedisSlidingWindowRateLimiter} so limits hold across replicas.
 */
@Component
@Profile({"dev", "test"})
public class InMemoryRateLimiter implements RateLimiter {

    private final int limit;
    private final long windowMillis;
    private final Map<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    public InMemoryRateLimiter(
            @Value("${loglens.ratelimit.events-per-minute:60000}") int limitPerMinute) {
        this.limit = limitPerMinute;
        this.windowMillis = 60_000;
    }

    @Override
    public boolean tryAcquire(String key, int cost) {
        long now = System.currentTimeMillis();
        Deque<Long> window = windows.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && window.peekFirst() <= now - windowMillis) {
                window.pollFirst();
            }
            if (window.size() + cost > limit) {
                return false;
            }
            for (int i = 0; i < cost; i++) {
                window.addLast(now);
            }
            return true;
        }
    }
}
