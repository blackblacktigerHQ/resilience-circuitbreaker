package com.blackblacktiger.circuitbreaker.core;

/**
 * Circuit breaker lifecycle states.
 */
public enum CircuitBreakerState {
    CLOSED,
    OPEN,
    HALF_OPEN
}
