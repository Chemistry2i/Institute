package com.server.TIMS.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class RateLimitingFilter extends OncePerRequestFilter {
    private static final long WINDOW_MS = 60_000L;
    private static final int AUTH_LIMIT_PER_MIN = 30;
    private static final int PORTAL_LIMIT_PER_MIN = 60;
    private static final int API_BURST_LIMIT_PER_MIN = 300;
    private static final int MAX_TRACKED_KEYS = 20_000;
    private static final DefaultRedisScript<Long> REDIS_INCREMENT_SCRIPT = new DefaultRedisScript<>("""
        local serverTime = redis.call('TIME')
        local nowMillis = tonumber(serverTime[1]) * 1000 + math.floor(tonumber(serverTime[2]) / 1000)
        local window = math.floor(nowMillis / 60000)
        local key = KEYS[1] .. ':' .. window
        local count = redis.call('INCR', key)
        if count == 1 then
          redis.call('EXPIRE', key, 70)
        end
        return count
        """, Long.class);

    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();
    private final AtomicLong lastDatabasePurge = new AtomicLong();
    private final JdbcTemplate jdbc;
    private final boolean databaseBacked;
    private final boolean redisBacked;
    private final StringRedisTemplate redis;
    private final boolean trustForwardedFor;

    public RateLimitingFilter(JdbcTemplate jdbc,
                              @Value("${app.security.rate-limit.mode:database}") String mode,
                              StringRedisTemplate redis,
                              @Value("${app.security.rate-limit.trust-forwarded-for:false}") boolean trustForwardedFor) {
        this.jdbc = jdbc;
        this.redis = redis;
        this.redisBacked = "redis".equalsIgnoreCase(mode);
        this.databaseBacked = !"local".equalsIgnoreCase(mode) && !redisBacked;
        this.trustForwardedFor = trustForwardedFor;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getServletPath();
        int limit = resolveLimit(path, request.getMethod());
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = extractClientIp(request);
        String bucketScope = path.startsWith("/auth") ? "auth"
            : limit == PORTAL_LIMIT_PER_MIN ? "portal" : "api";
        String bucketKey = clientIp + ":" + bucketScope;
        long now = Instant.now().toEpochMilli();

        long count;
        try {
            count = redisBacked ? incrementRedisCounter(bucketKey)
                : databaseBacked ? incrementSharedCounter(bucketKey, now) : incrementLocalCounter(bucketKey, now);
        } catch (RuntimeException exception) {
            response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Request rate limiting is temporarily unavailable.\"}");
            return;
        }

        if (count > limit) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", "60");
            response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Too many requests. Please try again later.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private long incrementRedisCounter(String key) {
        String redisKey = "tims:rate-limit:" + digest(key);
        Long count = redis.execute(REDIS_INCREMENT_SCRIPT, java.util.List.of(redisKey));
        if (count == null) throw new IllegalStateException("Redis did not return a rate-limit counter");
        return count;
    }

    private int incrementSharedCounter(String key, long now) {
        long windowStart = now - (now % WINDOW_MS);
        long previousPurge = lastDatabasePurge.get();
        if (now - previousPurge > 600_000L && lastDatabasePurge.compareAndSet(previousPurge, now)) {
            jdbc.update("DELETE FROM distributed_rate_limit_buckets WHERE window_start_ms < ?", now - WINDOW_MS);
        }
        jdbc.update("""
                INSERT INTO distributed_rate_limit_buckets (bucket_key, window_start_ms, request_count)
                VALUES (?, ?, 1)
                ON DUPLICATE KEY UPDATE
                  request_count = IF(window_start_ms = VALUES(window_start_ms), request_count + 1, 1),
                  window_start_ms = VALUES(window_start_ms)
                """, key, windowStart);
        Integer count = jdbc.queryForObject(
                "SELECT request_count FROM distributed_rate_limit_buckets WHERE bucket_key = ?", Integer.class, key);
        return count == null ? 0 : count;
    }

    private int incrementLocalCounter(String key, long now) {
        if (counters.size() > MAX_TRACKED_KEYS) {
            counters.entrySet().removeIf(entry -> now - entry.getValue().windowStart > WINDOW_MS);
        }
        WindowCounter counter = counters.compute(key, (ignored, existing) -> {
            if (existing == null || now - existing.windowStart >= WINDOW_MS) return new WindowCounter(now);
            return existing;
        });
        return counter.count.incrementAndGet();
    }

    private int resolveLimit(String path, String method) {
        if (path == null) return 0;
        if (path.equals("/actuator/health")) return 0;
        if (path.equals("/auth") || path.startsWith("/auth/")) return AUTH_LIMIT_PER_MIN;
        if ("POST".equalsIgnoreCase(method) && ("/admissions/applications".equals(path) || "/staff-hiring/applications".equals(path))) {
            return PORTAL_LIMIT_PER_MIN;
        }
        if (path.startsWith("/admissions/portal/")
            || path.startsWith("/examinations/external/")
            || path.startsWith("/documents/verify/")
            || path.startsWith("/students/id-cards/verify/")
            || path.startsWith("/internship/supervisor/")
            || path.startsWith("/staff-hiring/offers/")) {
            return PORTAL_LIMIT_PER_MIN;
        }
        return API_BURST_LIMIT_PER_MIN;
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = trustForwardedFor ? request.getHeader("X-Forwarded-For") : null;
        if (forwarded != null && !forwarded.isBlank()) {
            String candidate = forwarded.split(",")[0].trim().replaceAll("[^0-9A-Za-z.:_-]", "");
            if (!candidate.isEmpty()) {
                return candidate.length() > 64 ? candidate.substring(0, 64) : candidate;
            }
        }
        return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }

    private String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static final class WindowCounter {
        final long windowStart;
        final AtomicInteger count = new AtomicInteger(0);

        WindowCounter(long windowStart) {
            this.windowStart = windowStart;
        }
    }
}