package com.vedant.Api_Gateway.filter;

import com.vedant.Api_Gateway.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import org.springframework.http.HttpHeaders;

import java.nio.charset.StandardCharsets;

@Component
@Order(-1)
public class JwtAuthenticationFilter implements GlobalFilter {

    private static final String USER_HEADER = "X-User";
    private static final String ROLE_HEADER = "X-Role";
    private static final java.util.Set<String> PUBLIC_PATHS = java.util.Set.of(
            "/api/auth/login",
            "/api/auth/signup"
    );

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        // Never trust identity headers sent by the client: the services believe X-User / X-Role,
        // so a client could otherwise send "X-Role: ROLE_ADMIN" itself. Strip them on every request.
        ServerWebExchange cleaned = exchange.mutate()
                .request(WritableHeaders.edit(exchange.getRequest(), h -> {
                    h.remove(USER_HEADER);
                    h.remove(ROLE_HEADER);
                }))
                .build();

        if (cleaned.getRequest().getMethod() == HttpMethod.OPTIONS) {
            return chain.filter(cleaned);
        }

        String path = cleaned.getRequest().getURI().getPath();

        // Service-to-service endpoints (e.g. the answer key) are never reachable from outside.
        if (path.contains("/internal/")) {
            return onError(cleaned, "Not found", HttpStatus.NOT_FOUND);
        }

        // Only login and signup are public. Other /api/auth paths (admin/**, users) need a token.
        if (PUBLIC_PATHS.contains(path)) {
            return chain.filter(cleaned);
        }

        String authHeader = cleaned.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return onError(cleaned, "Missing Authorization Header", HttpStatus.UNAUTHORIZED);
        }

        String token = authHeader.substring(7);

        String username;
        String role;
        try {
            if (!jwtUtil.validateToken(token)) {
                return onError(cleaned, "Invalid Token", HttpStatus.UNAUTHORIZED);
            }
            username = jwtUtil.extractUsername(token);
            role = jwtUtil.extractRole(token);
        } catch (Exception e) { // malformed / bad signature / expired
            return onError(cleaned, "Invalid Token", HttpStatus.UNAUTHORIZED);
        }

        ServerHttpRequest mutatedRequest = new ServerHttpRequestDecorator(cleaned.getRequest()) {
            @Override
            public HttpHeaders getHeaders() {
                HttpHeaders headers = new HttpHeaders();
                headers.putAll(super.getHeaders());

                headers.set(HttpHeaders.AUTHORIZATION, authHeader);

                // set (not add): exactly one value, taken from the verified token
                headers.set(USER_HEADER, username);
                if (role != null) {
                    headers.set(ROLE_HEADER, role);
                }

                return headers;
            }
        };

        ServerWebExchange mutatedExchange = cleaned.mutate()
                .request(mutatedRequest)
                .build();

        return chain.filter(mutatedExchange);
    }

    private Mono<Void> onError(ServerWebExchange exchange, String err, HttpStatus status) {

        exchange.getResponse().setStatusCode(status);

        byte[] bytes = err.getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);

        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}
