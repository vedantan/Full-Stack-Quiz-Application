package com.vedant.quizService.exception;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final com.fasterxml.jackson.databind.ObjectMapper JSON = new com.fasterxml.jackson.databind.ObjectMapper();

    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleUnavailable(ServiceUnavailableException ex) {
        return body(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    /** Validation errors such as "No questions found for category" -> their status and message as JSON. */
    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleStatus(org.springframework.web.server.ResponseStatusException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        return body(status != null ? status : HttpStatus.BAD_REQUEST, ex.getReason());
    }

    /** A 4xx from a downstream service is passed through with its original status. */
    @ExceptionHandler(FeignException.FeignClientException.class)
    public ResponseEntity<Map<String, Object>> handleDownstreamClientError(FeignException.FeignClientException ex) {
        HttpStatus status = HttpStatus.resolve(ex.status());
        return body(status != null ? status : HttpStatus.BAD_REQUEST, downstreamMessage(ex));
    }

    /** The "message" field of the other service's JSON error, if there is one. */
    private static String downstreamMessage(FeignException ex) {
        try {
            String content = ex.contentUTF8();
            if (content != null && !content.isBlank()) {
                var node = JSON.readTree(content).get("message");
                if (node != null && !node.asText().isBlank()) return node.asText();
            }
        } catch (Exception ignored) {
            // not JSON
        }
        return "Downstream request rejected";
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
