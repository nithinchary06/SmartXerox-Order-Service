package com.smartxerox.order.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class OrderAdminKeyFilter extends OncePerRequestFilter {
    private static final String HEADER = "X-Order-Admin-Key";
    private final String configuredKey;
    public OrderAdminKeyFilter(String configuredKey) { this.configuredKey = configuredKey == null ? "" : configuredKey; }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        boolean status = "PATCH".equals(method) && path.matches("/api/v1/orders/[^/]+/status");
        boolean payment = "PATCH".equals(method) && path.matches("/api/v1/orders/[^/]+/payment");
        boolean list = "GET".equals(method) && path.matches("/api/v1/orders/shop/[^/]+");
        boolean internal = "GET".equals(method) && path.matches("/api/v1/orders/internal/[^/]+");
        return !(status || payment || list || internal);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                   FilterChain chain) throws ServletException, IOException {
        if (configuredKey.isBlank()) {
            response.setStatus(503); response.setContentType("application/json");
            response.getWriter().write("{\"status\":503,\"message\":\"Order admin key is not configured\"}"); return;
        }
        String supplied = request.getHeader(HEADER);
        boolean valid = supplied != null && MessageDigest.isEqual(configuredKey.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            response.setStatus(401); response.setContentType("application/json");
            response.getWriter().write("{\"status\":401,\"message\":\"Valid order admin key required\"}"); return;
        }
        chain.doFilter(request, response);
    }
}
