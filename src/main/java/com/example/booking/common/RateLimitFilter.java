package com.example.booking.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Rate limit đơn giản theo IP, in-memory — đủ cho demo một instance (không cần Redis).
 * Đếm theo cửa sổ phút, reset mỗi phút. Chỉ áp cho /api/** (endpoint đọc công khai, không auth).
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int LIMIT_PER_MINUTE = 120;

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    private record Bucket(long windowStart, AtomicInteger count) {
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!request.getRequestURI().startsWith("/api/")) {
            chain.doFilter(request, response);
            return;
        }

        var ip = clientIp(request);
        var now = System.currentTimeMillis();
        var windowStart = now - (now % 60_000);

        var bucket = buckets.compute(ip, (key, existing) -> {
            if (existing == null || existing.windowStart() != windowStart) {
                return new Bucket(windowStart, new AtomicInteger(0));
            }
            return existing;
        });

        if (bucket.count().incrementAndGet() > LIMIT_PER_MINUTE) {
            response.setStatus(429);
            response.setContentType("application/json;charset=UTF-8");
            response.setHeader("Retry-After", "60");
            response.getWriter().write("{\"message\":\"Quá nhiều yêu cầu, vui lòng thử lại sau\"}");
            return;
        }

        chain.doFilter(request, response);
    }

    private String clientIp(HttpServletRequest request) {
        var forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
