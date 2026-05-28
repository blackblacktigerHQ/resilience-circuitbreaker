package com.blackblacktiger.circuitbreaker.core;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

import java.util.Map;
import java.util.Set;

/**
 * Registry providing resource-specific circuit breaker instances.
 */
public interface CircuitBreakerRegistry {

    /**
     * Returns the circuit breaker for the given resource key.
     */
    CircuitBreaker get(ResourceKey resourceKey);

    /**
     * Returns resource keys for which {@link #get(ResourceKey)} has been invoked at least once.
     */
    default Set<ResourceKey> knownResourceKeys() {
        return Set.of();
    }

    /**
     * Returns the current state of each known resource key.
     */
    default Map<ResourceKey, CircuitBreakerState> currentStates() {
        return Map.of();
    }
}
