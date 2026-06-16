package com.nayaneyecare.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.nayaneyecare.service.SecurityLogger;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * PHASE 4: Dynamic Rate Limiting using Bucket4j + Caffeine cache.
 *
 * Enforces endpoint-specific limits based on client IP:
 * - Login Endpoints (/api/auth/login): 5 requests per minute (Stricter)
 * - Standard API Endpoints (/api/**): 100 requests per minute
 *
 * Uses Caffeine cache with TTL eviction to prevent unbounded memory growth.
 * For multi-instance deployments, replace with Redis-backed rate limiting.
 */
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitingFilter.class);

    // Caffeine caches with automatic eviction (max 10,000 entries, 10-min TTL)
    private final Cache<String, Bucket> loginBuckets = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterAccess(10, TimeUnit.MINUTES)
            .build();

    private final Cache<String, Bucket> apiBuckets = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterAccess(10, TimeUnit.MINUTES)
            .build();

    private final SecurityLogger securityLogger;

    public RateLimitingFilter(SecurityLogger securityLogger, io.micrometer.core.instrument.MeterRegistry meterRegistry) {
        this.securityLogger = securityLogger;
        // Register gauge for monitoring active bucket count
        meterRegistry.gauge("rate_limiter.active_buckets", this, RateLimitingFilter::getActiveBucketCount);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        if (!path.startsWith("/api/")) {
            // Do not rate limit static assets or non-API paths
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = getClientIP(request);

        Bucket bucket;
        if (path.equals("/api/auth/login")) {
            bucket = loginBuckets.get(clientIp, this::createNewLoginBucket);
        } else {
            bucket = apiBuckets.get(clientIp, this::createNewApiBucket);
        }

        if (bucket.tryConsume(1)) {
            filterChain.doFilter(request, response);
        } else {
            log.warn("Rate limit exceeded for IP: {} accessing path: {}", clientIp, path);
            securityLogger.logRequestError(request, "RATE_LIMIT_EXCEEDED", "Too many requests to " + path);

            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"RATE_LIMITED\", \"message\": \"Too many requests. Please try again later.\"}");
        }
    }

    private Bucket createNewLoginBucket(String key) {
        // 5 requests per minute for login
        Bandwidth limit = Bandwidth.builder()
                .capacity(5)
                .refillIntervally(5, Duration.ofMinutes(1))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private Bucket createNewApiBucket(String key) {
        // 100 requests per minute for general API
        Bandwidth limit = Bandwidth.builder()
                .capacity(100)
                .refillIntervally(100, Duration.ofMinutes(1))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private String getClientIP(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null || xfHeader.isEmpty()) {
            return request.getRemoteAddr();
        }
        return xfHeader.split(",")[0].trim();
    }

    /**
     * Returns the approximate number of active rate limit buckets (for monitoring).
     */
    public long getActiveBucketCount() {
        return loginBuckets.estimatedSize() + apiBuckets.estimatedSize();
    }
}
