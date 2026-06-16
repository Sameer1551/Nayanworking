package com.nayaneyecare.health;

import com.nayaneyecare.config.RateLimitingFilter;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom health indicator that reports rate limiter status.
 * Always reports UP (informational) with bucket count details.
 */
@Component
public class RateLimiterHealthIndicator implements HealthIndicator {

    private final RateLimitingFilter rateLimitingFilter;

    public RateLimiterHealthIndicator(RateLimitingFilter rateLimitingFilter) {
        this.rateLimitingFilter = rateLimitingFilter;
    }

    @Override
    public Health health() {
        long activeBuckets = rateLimitingFilter.getActiveBucketCount();
        return Health.up()
                .withDetail("activeBuckets", activeBuckets)
                .withDetail("maxBuckets", 10_000)
                .withDetail("implementation", "Caffeine (in-memory)")
                .build();
    }
}
