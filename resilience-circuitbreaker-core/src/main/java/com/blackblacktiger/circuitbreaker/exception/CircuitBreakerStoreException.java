package com.blackblacktiger.circuitbreaker.exception;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

/**
 * Thrown when the circuit breaker state store is unavailable or fails an operation.
 */
public class CircuitBreakerStoreException extends RuntimeException {

    private final ResourceKey resourceKey;

    public CircuitBreakerStoreException(ResourceKey resourceKey, String message, Throwable cause) {
        super(message, cause);
        this.resourceKey = resourceKey;
    }

    public CircuitBreakerStoreException(String message, Throwable cause) {
        super(message, cause);
        this.resourceKey = null;
    }

    public ResourceKey resourceKey() {
        return resourceKey;
    }
}
