package com.nayaneyecare.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Custom business metrics for monitoring application health and usage patterns.
 * Metrics are exposed via /actuator/prometheus for Grafana/Prometheus scraping.
 */
@Configuration
public class MetricsConfig {

    @Bean
    public Counter loginSuccessCounter(MeterRegistry registry) {
        return Counter.builder("auth.login.success")
                .description("Number of successful login attempts")
                .register(registry);
    }

    @Bean
    public Counter loginFailureCounter(MeterRegistry registry) {
        return Counter.builder("auth.login.failure")
                .description("Number of failed login attempts")
                .register(registry);
    }

    @Bean
    public Counter rateLimitTriggeredCounter(MeterRegistry registry) {
        return Counter.builder("rate_limit.triggered")
                .description("Number of rate limit violations")
                .register(registry);
    }

    @Bean
    public Counter signupCounter(MeterRegistry registry) {
        return Counter.builder("auth.signup.total")
                .description("Number of signup attempts")
                .register(registry);
    }

    @Bean
    public io.micrometer.core.instrument.Timer dashboardTimer(MeterRegistry registry) {
        return io.micrometer.core.instrument.Timer.builder("dashboard.computation.time")
                .description("Time taken to compute dashboard data")
                .register(registry);
    }
}
