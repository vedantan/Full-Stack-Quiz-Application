package com.vedant.Api_Gateway.controller;

import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Target of the gateway CircuitBreaker filters' fallbackUri (forward:/fallback/{service}).
 * Runs when a route's service is down, too slow, or its circuit is open.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    private static final Map<String, String> MESSAGES = Map.of(
            "question-service", "Question service is temporarily unavailable. Please try again shortly.",
            "quiz-service", "Quiz service is temporarily unavailable. Please try again shortly.",
            "auth-service", "Authentication service is temporarily unavailable. Please try again shortly."
    );

    @RequestMapping("/{service}")
    public Mono<ResponseEntity<Map<String, Object>>> fallback(@PathVariable String service, ServerWebExchange exchange) {
        Throwable cause = exchange.getAttribute(ServerWebExchangeUtils.CIRCUITBREAKER_EXECUTION_EXCEPTION_ATTR);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", HttpStatus.SERVICE_UNAVAILABLE.value());
        body.put("error", HttpStatus.SERVICE_UNAVAILABLE.getReasonPhrase());
        body.put("service", service);
        body.put("message", MESSAGES.getOrDefault(service, "Service is temporarily unavailable. Please try again shortly."));
        Object correlationId = exchange.getAttribute(com.vedant.Api_Gateway.filter.CorrelationIdFilter.ATTRIBUTE);
        if (correlationId != null) {
            body.put("correlationId", correlationId);
        }
        if (cause != null) {
            body.put("reason", cause.getClass().getSimpleName());
        }
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body));
    }
}
