package com.blackblacktiger.circuitbreaker.event;

/**
 * Types of circuit breaker events emitted to publishers.
 */
public enum CircuitBreakerEventType {
    STATE_CHANGED,
    CALL_ALLOWED,
    CALL_BLOCKED,
    CALL_SUCCESS,
    CALL_FAILURE,
    SLOW_CALL,
    HALF_OPEN_TRIAL_ALLOWED,
    HALF_OPEN_TRIAL_REJECTED,
    DRY_RUN_WOULD_BLOCK
}
