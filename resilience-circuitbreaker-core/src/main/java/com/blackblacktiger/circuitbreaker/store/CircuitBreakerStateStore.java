package com.blackblacktiger.circuitbreaker.store;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

import java.time.Duration;

/**
 * Abstraction for circuit breaker state persistence.
 */
public interface CircuitBreakerStateStore {

    CircuitBreakerStateSnapshot get(ResourceKey resourceKey);

    CircuitBreakerStateSnapshot updateAfterSuccess(
            ResourceKey resourceKey,
            CircuitBreakerConfig config,
            Duration duration);

    CircuitBreakerStateSnapshot updateAfterFailure(
            ResourceKey resourceKey,
            CircuitBreakerConfig config,
            Throwable throwable,
            Duration duration);

    CircuitBreakerStateSnapshot acquireHalfOpenTrial(ResourceKey resourceKey, CircuitBreakerConfig config);

    /**
     * Atomically attempts to reserve a half-open trial slot.
     * Returns {@code granted=false} when the circuit is not {@code HALF_OPEN} or the trial limit is reached.
     */
    HalfOpenTrialResult tryAcquireHalfOpenTrial(ResourceKey resourceKey, CircuitBreakerConfig config);
}
