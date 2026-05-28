package com.blackblacktiger.circuitbreaker.exception;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

/**
 * Thrown in LIVE mode when a call is blocked because the circuit is open.
 */
public final class CircuitBreakerOpenException extends RuntimeException {

    private final ResourceKey resourceKey;
    private final String reason;

    public CircuitBreakerOpenException(ResourceKey resourceKey, String reason) {
        super("Circuit breaker is OPEN for resource " + resourceKey + ": " + reason);
        this.resourceKey = resourceKey;
        this.reason = reason;
    }

    public ResourceKey resourceKey() {
        return resourceKey;
    }

    public String reason() {
        return reason;
    }
}
