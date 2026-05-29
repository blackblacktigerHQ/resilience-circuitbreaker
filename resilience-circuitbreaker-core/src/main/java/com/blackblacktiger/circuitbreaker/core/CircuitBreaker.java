package com.blackblacktiger.circuitbreaker.core;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

import java.time.Duration;

/**
 * Resource-level circuit breaker API.
 *
 * <p>Each instance protects one {@link ResourceKey}. Use {@link #execute(CheckedSupplier)} for the
 * common acquire → call → record flow, or the lower-level permission and record methods for custom
 * integration.
 *
 * <p>While {@link CircuitBreakerState#OPEN} in {@link CircuitBreakerMode#LIVE}, calls are rejected.
 * In {@link CircuitBreakerMode#DRY_RUN}, calls proceed but {@link CircuitBreakerDecision#isDryRunWouldBlock()}
 * indicates they would have been blocked.
 */
public interface CircuitBreaker {

    /**
     * Acquires permission, runs the supplier, and records success or failure from its outcome.
     *
     * @throws com.blackblacktiger.circuitbreaker.exception.CircuitBreakerOpenException in LIVE mode when the circuit rejects the call
     */
    <T> T execute(CheckedSupplier<T> supplier);

    /**
     * Acquires permission, runs the runnable, and records success or failure from its outcome.
     *
     * @throws com.blackblacktiger.circuitbreaker.exception.CircuitBreakerOpenException in LIVE mode when the circuit rejects the call
     */
    void executeVoid(CheckedRunnable runnable);

    /**
     * Checks whether a call may proceed and reserves a {@link CircuitBreakerState#HALF_OPEN} trial
     * slot when applicable.
     */
    CircuitBreakerDecision tryAcquirePermission();

    /**
     * Records a successful completed call.
     *
     * @param duration elapsed time of the call; compared to {@code slowCallThreshold} to count slow calls
     */
    void recordSuccess(Duration duration);

    /**
     * Records a failed completed call when the throwable counts as a failure per configuration.
     *
     * @param duration elapsed time of the call; compared to {@code slowCallThreshold} to count slow calls
     */
    void recordFailure(Throwable throwable, Duration duration);

    /** Returns the resource key this circuit breaker protects. */
    ResourceKey resourceKey();

    /** Returns the current lifecycle state (does not refresh timed transitions). */
    CircuitBreakerState currentState();
}
