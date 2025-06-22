package com.policyforge.pdp.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.policyforge.pdp.model.AuthorizationDecision;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Local decision cache using Caffeine with configurable TTL.
 */
@Component
public class DecisionCache {

    private final Cache<String, AuthorizationDecision> cache;

    public DecisionCache(
            @Value("${policyforge.cache.local.max-size:10000}") int maxSize,
            @Value("${policyforge.cache.local.ttl-seconds:300}") int ttlSeconds) {
        this.cache = Caffeine.newBuilder()
                .maximumSize(maxSize)
                .expireAfterWrite(ttlSeconds, TimeUnit.SECONDS)
                .recordStats()
                .build();
    }

    public AuthorizationDecision get(String key) {
        return cache.getIfPresent(key);
    }

    public void put(String key, AuthorizationDecision decision) {
        cache.put(key, decision);
    }

    public void invalidate(String key) {
        cache.invalidate(key);
    }

    public void invalidateAll() {
        cache.invalidateAll();
    }

    public long size() {
        return cache.estimatedSize();
    }

    public com.github.benmanes.caffeine.cache.stats.CacheStats stats() {
        return cache.stats();
    }
}
