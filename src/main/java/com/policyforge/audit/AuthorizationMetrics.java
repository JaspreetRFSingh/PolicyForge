package com.policyforge.audit;

import io.micrometer.core.instrument.*;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Exposes authorization metrics to Prometheus via Micrometer.
 */
@Component
public class AuthorizationMetrics {

    private final MeterRegistry meterRegistry;
    private final Timer decisionLatencyTimer;
    private final Counter cacheHitCounter;
    private final Counter cacheMissCounter;
    private final Counter evaluationErrorCounter;
    private final Counter deniedCounter;
    private final Counter allowedCounter;
    private final AtomicInteger activePolicyCount;

    public AuthorizationMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;

        this.decisionLatencyTimer = Timer.builder("policyforge.decision.latency")
                .description("Time taken to evaluate an authorization decision")
                .register(meterRegistry);

        this.cacheHitCounter = Counter.builder("policyforge.cache.hits")
                .description("Number of cache hits")
                .register(meterRegistry);

        this.cacheMissCounter = Counter.builder("policyforge.cache.misses")
                .description("Number of cache misses")
                .register(meterRegistry);

        this.evaluationErrorCounter = Counter.builder("policyforge.evaluation.errors")
                .description("Number of policy evaluation errors")
                .register(meterRegistry);

        this.deniedCounter = Counter.builder("policyforge.decisions.denied")
                .description("Number of denied authorization decisions")
                .register(meterRegistry);

        this.allowedCounter = Counter.builder("policyforge.decisions.allowed")
                .description("Number of allowed authorization decisions")
                .register(meterRegistry);

        this.activePolicyCount = AtomicInteger.builder("policyforge.policies.active")
                .description("Number of active policies")
                .register(meterRegistry);
    }

    public void recordDecision(boolean allowed, long latencyMs) {
        if (allowed) {
            allowedCounter.increment();
        } else {
            deniedCounter.increment();
        }
        decisionLatencyTimer.record(latencyMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    public void recordCacheHit() {
        cacheHitCounter.increment();
    }

    public void recordCacheMiss() {
        cacheMissCounter.increment();
    }

    public void recordError() {
        evaluationErrorCounter.increment();
    }

    public void setActivePolicyCount(int count) {
        activePolicyCount.set(count);
    }

    public Timer getDecisionLatencyTimer() {
        return decisionLatencyTimer;
    }
}
