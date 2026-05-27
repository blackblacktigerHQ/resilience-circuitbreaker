package com.blackblacktiger.circuitbreaker.core;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

/**
 * Result of attempting to acquire permission to execute a protected call.
 */
public final class CircuitBreakerDecision {

    private final boolean allowed;
    private final boolean dryRunWouldBlock;
    private final CircuitBreakerState state;
    private final CircuitBreakerMode mode;
    private final String reason;
    private final ResourceKey resourceKey;

    private CircuitBreakerDecision(
            boolean allowed,
            boolean dryRunWouldBlock,
            CircuitBreakerState state,
            CircuitBreakerMode mode,
            String reason,
            ResourceKey resourceKey) {
        this.allowed = allowed;
        this.dryRunWouldBlock = dryRunWouldBlock;
        this.state = state;
        this.mode = mode;
        this.reason = reason;
        this.resourceKey = resourceKey;
    }

    public static CircuitBreakerDecision allowed(
            CircuitBreakerState state,
            CircuitBreakerMode mode,
            ResourceKey resourceKey) {
        return new CircuitBreakerDecision(true, false, state, mode, "Call allowed", resourceKey);
    }

    public static CircuitBreakerDecision blocked(
            CircuitBreakerState state,
            CircuitBreakerMode mode,
            String reason,
            ResourceKey resourceKey) {
        return new CircuitBreakerDecision(false, false, state, mode, reason, resourceKey);
    }

    public static CircuitBreakerDecision dryRunWouldBlock(
            CircuitBreakerState state,
            String reason,
            ResourceKey resourceKey) {
        return new CircuitBreakerDecision(true, true, state, CircuitBreakerMode.DRY_RUN, reason, resourceKey);
    }

    public boolean isAllowed() {
        return allowed;
    }

    public boolean isDryRunWouldBlock() {
        return dryRunWouldBlock;
    }

    public CircuitBreakerState state() {
        return state;
    }

    public CircuitBreakerMode mode() {
        return mode;
    }

    public String reason() {
        return reason;
    }

    public ResourceKey resourceKey() {
        return resourceKey;
    }
}
