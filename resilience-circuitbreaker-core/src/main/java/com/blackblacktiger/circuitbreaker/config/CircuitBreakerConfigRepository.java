package com.blackblacktiger.circuitbreaker.config;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

/**
 * Provides circuit breaker configuration for a resource key.
 */
public interface CircuitBreakerConfigRepository {

    /**
     * Returns the effective configuration for the given resource key.
     */
    CircuitBreakerConfig getConfig(ResourceKey resourceKey);
}
