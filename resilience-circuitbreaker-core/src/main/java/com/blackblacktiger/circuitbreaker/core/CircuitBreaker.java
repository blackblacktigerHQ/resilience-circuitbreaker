package com.blackblacktiger.circuitbreaker.core;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

import java.time.Duration;

/**
 * Resource-level circuit breaker API.
 */
public interface CircuitBreaker {

    /**
     * Executes a supplier through the circuit breaker.
     */
    <T> T execute(CheckedSupplier<T> supplier);

    /**
     * Executes a runnable through the circuit breaker.
     */
    void executeVoid(CheckedRunnable runnable);

    /**
     * Attempts to acquire permission to execute a protected call.
     */
    CircuitBreakerDecision tryAcquirePermission();

    /**
     * Records a successful call outcome.
     */
    void recordSuccess(Duration duration);

    /**
     * Records a failed call outcome.
     */
    void recordFailure(Throwable throwable, Duration duration);

    /**
     * Returns the resource key this circuit breaker protects.
     */
    ResourceKey resourceKey();

    /**
     * Returns the current circuit state snapshot.
     */
    CircuitBreakerState currentState();
}
