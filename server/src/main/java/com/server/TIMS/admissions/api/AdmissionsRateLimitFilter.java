package com.server.TIMS.admissions.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Protects public admissions submission and applicant-portal endpoints from
 * brute-force enumeration and automated spam using a bounded, per-IP
 * fixed-window rate limiter.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class AdmissionsRateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_SECONDS = 60L;
    private static final int MAX_TRACKED_KEYS = 20_000;

    private final int submitLimitPerMinute;
    private final int portalLimitPerMinute;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public AdmissionsRateLimitFilter(
        @Value("${app.admissions.rate-limit.submit-per-minute:10}") int submitLimitPerMinute,
        @Value("${app.admissions.rate-limit.portal-per-minute:60}") int portalLimitPerMinute
    ) {
        this.submitLimitPerMinute = Math.max(1, submitLimitPerMinute);
        this.portalLimitPerMinute = Math.max(5, portalLimitPerMinute);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String bucketType = null;
        int limit = 0;
        if ("POST".equalsIgnoreCase(request.getMethod()) && path.endsWith("/admissions/applications")) {
            bucketType = "submit";
            limit = submitLimitPerMinute;
        } else if (path.contains("/admissions/portal/")) {
            bucketType = "portal";
            limit = portalLimitPerMinute;
        }

        if (bucketType == null) {
            filterChain.doFilter(request, response);
            return;
        }

        long nowEpoch = Instant.now().getEpochSecond();
        long currentWindow = nowEpoch / WINDOW_SECONDS;
        String key = bucketType + ":" + clientIp(request);

        evictIfNeeded(currentWindow);
        WindowCounter counter = counters.compute(key, (k, existing) -> {
            if (existing == null || existing.window != currentWindow) {
                return new WindowCounter(currentWindow, new AtomicInteger(1));
            }
            existing.count.incrementAndGet();
            return existing;
        });

        int count = counter.count.get();
        if (count > limit) {
            long retryAfter = Math.max(1L, ((currentWindow + 1) * WINDOW_SECONDS) - nowEpoch);
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(
                "{\"error\":\"Too many requests. Please wait " + retryAfter + " seconds and try again.\"}"
            );
            return;
        }

        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, limit - count)));
        filterChain.doFilter(request, response);
    }

    private void evictIfNeeded(long currentWindow) {
        if (counters.size() < MAX_TRACKED_KEYS) return;
        counters.entrySet().removeIf(entry -> entry.getValue().window < currentWindow);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            String first = (comma >= 0 ? forwarded.substring(0, comma) : forwarded).trim();
            if (!first.isEmpty()) return first;
        }
        String remote = request.getRemoteAddr();
        return remote == null || remote.isBlank() ? "unknown" : remote;
    }

    private record WindowCounter(long window, AtomicInteger count) {}
}
