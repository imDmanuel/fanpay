package com.fanpay.gateway.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthFilter implements GlobalFilter, Ordered {
    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        String path = exchange.getRequest().getURI().getPath();
        log.info("Processing gateway request path={}", path);

        String requestId = exchange.getRequest().getId();
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }

        final String finalRequestId = requestId;

        ServerWebExchange mutatedExchange = exchange.mutate().request(r -> r.headers(headers -> {
            headers.add("X-Request-Id", finalRequestId);
        })).build();

        // Skip public endpoints
        if (path.startsWith("/api/v1/auth")) {
            log.info("Skipping JWT authentication for public path={}", path);

            return chain.filter(mutatedExchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.info("Rejecting request due to missing or invalid Authorization header for path={}", path);
            return writeError(mutatedExchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header",
                    requestId);
        }

        String token = authHeader.substring(7);

        if (!jwtService.isTokenValid(token)) {
            log.info("Rejecting request due to invalid or expired token for path={}", path);
            return writeError(mutatedExchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token", requestId);
        }

        Claims claims = jwtService.extractAllClaims(token);

        String userId = claims.getSubject();
        String role = claims.get("role", String.class);

        boolean isAdminRoute = path.startsWith("/api/v1/admin");

        if (isAdminRoute && !"ADMIN".equals(role)) {
            log.info("Rejecting admin route access for userId={} path={}", userId, path);
            return writeError(mutatedExchange, HttpStatus.FORBIDDEN, "Access denied: admin role required", requestId);
        }

        ServerWebExchange authenticatedExchange = mutatedExchange.mutate()
                .request(r -> r.headers(headers -> {
                    headers.add("X-User-Id", userId);
                    headers.add("X-User-Role", role);
                }))
                .build();

        log.info("Gateway authentication succeeded for userId={} role={} path={}", userId, role, path);

        return chain.filter(authenticatedExchange);
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String message, String requestId) {
        try {
            log.info("Writing gateway error response status={} path={} message={}", status.value(),
                    exchange.getRequest().getPath().value(), message);

            GatewayApiError body = new GatewayApiError(
                    Instant.now(),
                    status.value(),
                    status.getReasonPhrase(),
                    message,
                    exchange.getRequest().getPath().value(),
                    "gateway",
                    requestId,
                    List.of()

            );

            byte[] bytes = objectMapper.writeValueAsBytes(body);

            exchange.getResponse().setStatusCode(status);
            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
            exchange.getResponse().getHeaders().set(HttpHeaders.CONTENT_LENGTH, String.valueOf(bytes.length));

            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));

        } catch (Exception e) {
            log.error("Failed to write gateway error response for path={}", exchange.getRequest().getPath().value(), e);
            exchange.getResponse().setStatusCode(HttpStatus.INTERNAL_SERVER_ERROR);
            byte[] fallback = "{\"status\":500,\"error\":\"Internal Server Error\",\"message\":\"Failed to write error response\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(fallback)));
        }
    }

    @Override
    public int getOrder() {
        return -1; // This tells it to run early
    }
}
