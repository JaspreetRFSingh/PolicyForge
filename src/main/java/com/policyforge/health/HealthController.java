package com.policyforge.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Health indicator for Kubernetes readiness and liveness probes.
 */
@Component
public class HealthController implements HealthIndicator {

    private final StringRedisTemplate redisTemplate;

    public HealthController(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public Health health() {
        try {
            // Check Redis connectivity
            boolean redisUp = pingRedis();
            return Health.up()
                    .withDetail("redis", redisUp ? "up" : "down")
                    .withDetail("service", "PolicyForge Authorization Service")
                    .build();
        } catch (Exception e) {
            return Health.down()
                    .withDetail("redis", "error: " + e.getMessage())
                    .build();
        }
    }

    private boolean pingRedis() {
        try {
            return "PONG".equals(redisTemplate.getConnectionFactory()
                    .getConnection()
                    .ping());
        } catch (Exception e) {
            return false;
        }
    }
}
