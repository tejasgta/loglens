package io.github.tejasgta.loglens.ingest.ratelimit;

/** Sliding-window rate limiter, keyed per tenant. */
public interface RateLimiter {

    /**
     * @return true if {@code cost} permits are available within the current window for the key
     */
    boolean tryAcquire(String key, int cost);
}
