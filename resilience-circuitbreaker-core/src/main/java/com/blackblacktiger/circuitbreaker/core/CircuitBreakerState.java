package com.blackblacktiger.circuitbreaker.core;

/**
 * Circuit breaker lifecycle states.
 */
public enum CircuitBreakerState {

    /** Normal operation; sliding-window metrics drive rate-based opening. */
    CLOSED,

    /** Calls are blocked in LIVE mode until {@code openUntil} elapses. */
    OPEN,

    /** Limited trial calls test recovery; trial counters drive closing or reopening. */
    HALF_OPEN
}
