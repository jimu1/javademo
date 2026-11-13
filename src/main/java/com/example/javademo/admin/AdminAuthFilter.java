package com.example.javademo.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Server-side gate for every /admin/* request: the caller must present the
 * configured admin token in the X-Admin-Token header. Comparison is constant
 * time to avoid timing side channels. The token is never logged.
 */
public class AdminAuthFilter extends OncePerRequestFilter {

    private final AdminOpsProperties properties;
    private final ObjectMapper objectMapper;

    public AdminAuthFilter(AdminOpsProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String expected = properties.getToken();
        if (expected == null || expected.isEmpty()) {
            reject(response);
            return;
        }
        String provided = request.getHeader("X-Admin-Token");
        if (provided == null || !constantTimeEquals(provided, expected)) {
            reject(response);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(response.getWriter(), Map.of("error", "Unauthorized"));
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
