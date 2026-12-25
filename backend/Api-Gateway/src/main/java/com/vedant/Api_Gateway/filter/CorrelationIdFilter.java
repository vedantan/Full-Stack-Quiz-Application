package com.vedant.Api_Gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Gives every request a correlation ID and passes it on, so one user action can be followed
 * through the gateway and every service's logs (grep the ID).
 *
 * - Reuses the client's X-Correlation-Id if it looks safe, else generates a UUID.
 * - Adds it to the request sent to the service and to the response sent back to the client.
 * - Logs one access line per request: method, path, status, duration.
 *
 * Runs first (before JwtAuthenticationFilter), so even rejected requests get an ID.
 */
@Component
public class CorrelationIdFilter implements GlobalFilter, Ordered {

    public static final String HEADER = "X-Correlation-Id";
    public static final String ATTRIBUTE = "correlationId";

    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);
    /** Letters, digits, '-' and '_' only, max 64: a client cannot inject newlines or junk into our logs. */
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String incoming = exchange.getRequest().getHeaders().getFirst(HEADER);
        String correlationId = (incoming != null && SAFE_ID.matcher(incoming).matches())
                ? incoming
                : UUID.randomUUID().toString();

        ServerHttpRequest request = WritableHeaders.edit(exchange.getRequest(), h -> h.set(HEADER, correlationId));
        ServerWebExchange withId = exchange.mutate().request(request).build();
        withId.getAttributes().put(ATTRIBUTE, correlationId);
        withId.getResponse().getHeaders().set(HEADER, correlationId);

        long start = System.currentTimeMillis();
        String method = String.valueOf(request.getMethod());
        String path = request.getURI().getPath();

        return chain.filter(withId).doFinally(signal -> {
            var status = withId.getResponse().getStatusCode();
            log.info("[{}] {} {} -> {} ({} ms)", correlationId, method, path,
                    status == null ? "-" : status.value(), System.currentTimeMillis() - start);
        });
    }
}
