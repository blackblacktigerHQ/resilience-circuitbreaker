package com.blackblacktiger.circuitbreaker.store;

/**
 * Result of an atomic half-open trial acquisition attempt.
 *
 * @param granted  whether a trial slot was reserved under concurrency
 * @param snapshot state after the attempt (incremented when {@code granted} is {@code true})
 */
public record HalfOpenTrialResult(boolean granted, CircuitBreakerStateSnapshot snapshot) {
}
