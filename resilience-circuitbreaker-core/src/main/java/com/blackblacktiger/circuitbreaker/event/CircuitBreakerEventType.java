package com.blackblacktiger.circuitbreaker.event;

/**
 * Types of circuit breaker events emitted to {@link CircuitBreakerEventPublisher} implementations.
 */
public enum CircuitBreakerEventType {

    /** Circuit moved between {@code CLOSED}, {@code OPEN}, or {@code HALF_OPEN}. */
    STATE_CHANGED,

    /** A call was permitted to proceed. */
    CALL_ALLOWED,

    /** A call was rejected because the circuit is OPEN (LIVE mode). */
    CALL_BLOCKED,

    /** A completed call succeeded. */
    CALL_SUCCESS,

    /** A completed call failed and counted against the circuit. */
    CALL_FAILURE,

    /** A completed call exceeded the configured slow-call threshold. */
    SLOW_CALL,

    /** A half-open trial slot was reserved. */
    HALF_OPEN_TRIAL_ALLOWED,

    /** A half-open trial was denied (not HALF_OPEN or trial limit reached). */
    HALF_OPEN_TRIAL_REJECTED,

    /** DRY_RUN mode: call proceeded but would have been blocked in LIVE mode. */
    DRY_RUN_WOULD_BLOCK
}
