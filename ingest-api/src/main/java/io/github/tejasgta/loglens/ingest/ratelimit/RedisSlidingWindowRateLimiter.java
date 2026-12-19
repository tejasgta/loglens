package io.github.tejasgta.loglens.ingest.ratelimit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sliding-window limiter shared across ingest-api replicas.
 *
 * <p>Events are members of a per-tenant sorted set scored by timestamp (millis);
 * a Lua script prunes expired entries, checks the count, and appends atomically —
 * no race between the check and the add.
 */
@Component
@Profile("!dev & !test")
public class RedisSlidingWindowRateLimiter implements RateLimiter {

    private static final String LUA = """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local window = tonumber(ARGV[2])
            local limit = tonumber(ARGV[3])
            local cost = tonumber(ARGV[4])
            redis.call('ZREMRANGEBYSCORE', key, 0, now - window)
            if redis.call('ZCARD', key) + cost > limit then
                return 0
            end
            for i = 1, cost do
                redis.call('ZADD', key, now, now .. ':' .. i .. ':' .. math.random())
            end
            redis.call('PEXPIRE', key, window)
            return 1
            """;

    private final StringRedisTemplate redis;
    private final int limit;
    private final long windowMillis;

    public RedisSlidingWindowRateLimiter(
            StringRedisTemplate redis,
            @Value("${loglens.ratelimit.events-per-minute:60000}") int limitPerMinute) {
        this.redis = redis;
        this.limit = limitPerMinute;
        this.windowMillis = 60_000;
    }

    @Override
    public boolean tryAcquire(String key, int cost) {
        Long result = redis.execute(
                new DefaultRedisScript<>(LUA, Long.class),
                List.of("ratelimit:" + key),
                String.valueOf(System.currentTimeMillis()),
                String.valueOf(windowMillis),
                String.valueOf(limit),
                String.valueOf(cost));
        return result != null && result == 1L;
    }
}
