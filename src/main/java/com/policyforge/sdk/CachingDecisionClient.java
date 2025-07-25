package com.policyforge.sdk;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Caching wrapper for PolicyForgeClient.
 * Caches decisions locally to reduce network calls.
 */
public class CachingDecisionClient {

    private final PolicyForgeClient delegate;
    private final Cache<String, PolicyForgeClient.DecisionResult> cache;

    public CachingDecisionClient(String baseUrl, int maxCacheSize, int ttlSeconds) {
        this.delegate = new PolicyForgeClient(baseUrl);
        this.cache = Caffeine.newBuilder()
                .maximumSize(maxCacheSize)
                .expireAfterWrite(ttlSeconds, TimeUnit.SECONDS)
                .build();
    }

    public CachingDecisionClient(String baseUrl) {
        this(baseUrl, 1000, 300);
    }

    /**
     * Checks authorization with cache.
     */
    public CompletableFuture<PolicyForgeClient.DecisionResult> isAuthorized(String subjectId, String action,
                                                                            String resource, Map<String, String> context,
                                                                            String token) {
        String cacheKey = subjectId + ":" + action + ":" + resource + ":" + (context != null ? context.hashCode() : 0);

        PolicyForgeClient.DecisionResult cached = cache.getIfPresent(cacheKey);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }

        return delegate.isAuthorized(subjectId, action, resource, context, token)
                .thenApply(result -> {
                    if (!result.matchedPolicies().isEmpty()) {
                        cache.put(cacheKey, result);
                    }
                    return result;
                });
    }

    public void invalidateCache() {
        cache.invalidateAll();
    }

    public long cacheSize() {
        return cache.estimatedSize();
    }
}
