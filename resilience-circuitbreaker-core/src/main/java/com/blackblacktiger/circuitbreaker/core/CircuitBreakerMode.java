package com.blackblacktiger.circuitbreaker.core;

/**
 * Controls whether circuit breaker decisions are enforced or observed only.
 */
public enum CircuitBreakerMode {
    /**
     * Enforce circuit breaker decisions and block calls when the circuit is open.
     */
    LIVE,

    /**
     * Never block protected calls; emit events describing what would have happened in LIVE mode.
     */
    DRY_RUN
}
