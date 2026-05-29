package com.blackblacktiger.circuitbreaker.store;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

import java.time.Duration;

/**
 * Abstraction for circuit breaker state persistence.
 *
 * <p>Implementations must apply the same transition rules as the core state machine and be safe under
 * concurrent access (for example optimistic locking in Redis).
 */
public interface CircuitBreakerStateStore {

    /**
     * Returns the current snapshot, refreshing timed transitions (OPEN → HALF_OPEN, time-based window
     * eviction) as needed.
     */
    CircuitBreakerStateSnapshot get(ResourceKey resourceKey);

    /**
     * Records a successful call and returns the updated snapshot.
     *
     * @param duration elapsed call time used for slow-call detection
     */
    CircuitBreakerStateSnapshot updateAfterSuccess(
            ResourceKey resourceKey,
            CircuitBreakerConfig config,
            Duration duration);

    /**
     * Records a failed call when the throwable counts as a failure, and returns the updated snapshot.
     *
     * @param duration elapsed call time used for slow-call detection
     */
    CircuitBreakerStateSnapshot updateAfterFailure(
            ResourceKey resourceKey,
            CircuitBreakerConfig config,
            Throwable throwable,
            Duration duration);

    /**
     * Reserves a half-open trial slot and returns the updated snapshot. Use
     * {@link #tryAcquireHalfOpenTrial} when the caller needs to distinguish a denied trial.
     */
    CircuitBreakerStateSnapshot acquireHalfOpenTrial(ResourceKey resourceKey, CircuitBreakerConfig config);

    /**
     * Atomically attempts to reserve a half-open trial slot.
     *
     * @return {@code granted=false} when the circuit is not {@code HALF_OPEN} or the trial limit is reached
     */
    HalfOpenTrialResult tryAcquireHalfOpenTrial(ResourceKey resourceKey, CircuitBreakerConfig config);
}
