package com.vedant.quizService.exception;

/** Thrown by a fallback when a downstream service cannot serve the request. Mapped to HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
