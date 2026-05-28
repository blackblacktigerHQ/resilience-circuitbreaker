package com.blackblacktiger.circuitbreaker.example.web;

import com.blackblacktiger.circuitbreaker.exception.CircuitBreakerOpenException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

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

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        FieldError::getDefaultMessage,
                        (first, second) -> first,
                        LinkedHashMap::new));
        return Map.of(
                "error", "VALIDATION_FAILED",
                "fields", fieldErrors);
    }
}
