package com.atelierflow.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Basic per-instance throttling for public authentication endpoints.
 * In-memory counters are intentionally a first layer, not a replacement
 * for a shared rate limiter at the trusted ingress in multi-instance deployments.
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final Duration LOGIN_WINDOW = Duration.ofMinutes(15);
    private static final Duration REGISTER_WINDOW = Duration.ofHours(1);
    private static final int LOGIN_PER_IDENTIFIER = 5;
    private static final int LOGIN_PER_IP = 30;
    private static final int REGISTER_PER_IP = 5;
    private static final int REFRESH_PER_IP = 30;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicLong requestCounter = new AtomicLong();
    private final ObjectMapper objectMapper;

    public AuthRateLimitFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        return !"/api/v1/auth/login".equals(path)
                && !"/api/v1/auth/register".equals(path)
                && !"/api/v1/auth/refresh".equals(path);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String ip = request.getRemoteAddr();
        Decision decision;

        if ("/api/v1/auth/login".equals(request.getServletPath())) {
            String identifier = request.getParameter("identifier");
            // JSON requests do not expose body fields as servlet parameters. The
            // identifier is therefore read from a bounded header supplied by the client.
            if (identifier == null || identifier.isBlank()) {
                identifier = request.getHeader("X-Auth-Identifier");
            }
            String normalized = identifier == null ? "unknown" : identifier.trim().toLowerCase();
            decision = check("login:ip:" + ip, LOGIN_PER_IP, LOGIN_WINDOW);
            if (decision.allowed()) {
                decision = check("login:identity:" + ip + ":" + digest(normalized),
                        LOGIN_PER_IDENTIFIER, LOGIN_WINDOW);
            }
        } else if ("/api/v1/auth/register".equals(request.getServletPath())) {
            decision = check("register:ip:" + ip, REGISTER_PER_IP, REGISTER_WINDOW);
        } else {
            decision = check("refresh:ip:" + ip, REFRESH_PER_IP, LOGIN_WINDOW);
        }

        cleanupOccasionally();
        if (!decision.allowed()) {
            response.setStatus(429);
            response.setHeader("Retry-After", Long.toString(Math.max(1, decision.retryAfterSeconds())));
            response.setHeader("Cache-Control", "no-store");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            objectMapper.writeValue(response.getWriter(), Map.of(
                    "error", "Trop de tentatives. Veuillez patienter avant de réessayer."
            ));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private Decision check(String key, int limit, Duration duration) {
        long now = System.nanoTime();
        long windowNanos = duration.toNanos();
        Window updated = windows.compute(key, (ignored, current) -> {
            if (current == null || now - current.startedAtNanos() >= windowNanos) {
                return new Window(now, 1);
            }
            return new Window(current.startedAtNanos(), current.count() + 1);
        });

        if (updated.count() <= limit) {
            return new Decision(true, 0);
        }
        long elapsed = now - updated.startedAtNanos();
        long remaining = Math.max(1, (windowNanos - elapsed) / 1_000_000_000L);
        return new Decision(false, remaining);
    }

    private void cleanupOccasionally() {
        if (requestCounter.incrementAndGet() % 1000 != 0) {
            return;
        }
        long now = System.nanoTime();
        windows.entrySet().removeIf(entry -> now - entry.getValue().startedAtNanos()
                > REGISTER_WINDOW.toNanos() * 2);
    }

    private String digest(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    private record Window(long startedAtNanos, int count) {}
    private record Decision(boolean allowed, long retryAfterSeconds) {}
}
