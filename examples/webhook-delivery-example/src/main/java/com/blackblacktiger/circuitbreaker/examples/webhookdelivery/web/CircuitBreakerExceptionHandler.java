package com.blackblacktiger.circuitbreaker.examples.webhookdelivery.web;

import com.blackblacktiger.circuitbreaker.exception.CircuitBreakerOpenException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class CircuitBreakerExceptionHandler {

    @ExceptionHandler(CircuitBreakerOpenException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Map<String, Object> handleCircuitOpen(CircuitBreakerOpenException ex) {
        return Map.of(
                "error", "CIRCUIT_OPEN",
                "resourceKey", ex.resourceKey().toCanonicalString(),
                "reason", ex.reason());
    }
}
