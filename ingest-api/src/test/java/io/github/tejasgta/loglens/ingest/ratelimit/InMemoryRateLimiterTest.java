package io.github.tejasgta.loglens.ingest.ratelimit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryRateLimiterTest {

    @Test
    void allowsUpToLimit() {
        RateLimiter limiter = new InMemoryRateLimiter(10);
        assertTrue(limiter.tryAcquire("t1", 6));
        assertTrue(limiter.tryAcquire("t1", 4));
    }

    @Test
    void deniesBeyondLimit() {
        RateLimiter limiter = new InMemoryRateLimiter(10);
        assertTrue(limiter.tryAcquire("t1", 10));
        assertFalse(limiter.tryAcquire("t1", 1));
    }

    @Test
    void keysAreIsolated() {
        RateLimiter limiter = new InMemoryRateLimiter(5);
        assertTrue(limiter.tryAcquire("t1", 5));
        assertTrue(limiter.tryAcquire("t2", 5));
        assertFalse(limiter.tryAcquire("t2", 1));
    }
}
