package com.vedant.Api_Gateway.filter;

import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;

import java.util.function.Consumer;

/**
 * Incoming request headers are read-only in Spring WebFlux, and request.mutate().headers(...) can
 * still hit the read-only map (UnsupportedOperationException). This wraps the request with an
 * edited, writable copy of its headers instead.
 */
final class WritableHeaders {

    private WritableHeaders() {
    }

    static ServerHttpRequest edit(ServerHttpRequest request, Consumer<HttpHeaders> changes) {
        HttpHeaders copy = new HttpHeaders();
        request.getHeaders().forEach((name, values) -> copy.put(name, new java.util.ArrayList<>(values)));
        changes.accept(copy);
        return new ServerHttpRequestDecorator(request) {
            @Override
            public HttpHeaders getHeaders() {
                return copy;
            }
        };
    }
}
