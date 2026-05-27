package com.blackblacktiger.circuitbreaker.core;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

/**
 * Registry providing resource-specific circuit breaker instances.
 */
public interface CircuitBreakerRegistry {

    /**
     * Returns the circuit breaker for the given resource key.
     */
    CircuitBreaker get(ResourceKey resourceKey);
}
