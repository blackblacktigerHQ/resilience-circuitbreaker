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
     * Never block protected calls. Use to calibrate thresholds from logs and events, then switch to LIVE.
     */
    DRY_RUN
}
