package com.smartassess.auth.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SensitiveEndpointRateLimitFilter extends OncePerRequestFilter {
    private static final int WINDOW_SECONDS = 60;
    private static final int MAX_REQUESTS = 10;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!isSensitivePost(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        String key = request.getRemoteAddr() + ":" + request.getRequestURI();
        long now = Instant.now().getEpochSecond();
        Window window = windows.compute(key, (ignored, current) -> {
            if (current == null || now >= current.startedAt + WINDOW_SECONDS) {
                return new Window(now, 1);
            }
            return new Window(current.startedAt, current.count + 1);
        });

        if (window.count > MAX_REQUESTS) {
            response.setHeader("Retry-After", String.valueOf(WINDOW_SECONDS));
            response.sendError(HttpStatus.TOO_MANY_REQUESTS.value(), "Too many requests");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean isSensitivePost(HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) return false;
        String uri = request.getRequestURI();
        return uri.endsWith("/auth/register") || uri.endsWith("/auth/login") || uri.endsWith("/auth/refresh");
    }

    private record Window(long startedAt, int count) {}
}
