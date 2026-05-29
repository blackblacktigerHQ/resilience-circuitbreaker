package com.blackblacktiger.circuitbreaker.core;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

/**
 * Result of attempting to acquire permission to execute a protected call.
 *
 * <p>In {@link CircuitBreakerMode#DRY_RUN}, {@link #isAllowed()} remains {@code true} even when the
 * circuit would block in LIVE mode; check {@link #isDryRunWouldBlock()} for that case.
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

    /** Permission granted in LIVE mode. */
    public static CircuitBreakerDecision allowed(
            CircuitBreakerState state,
            CircuitBreakerMode mode,
            ResourceKey resourceKey) {
        return new CircuitBreakerDecision(true, false, state, mode, "Call allowed", resourceKey);
    }

    /** Permission denied in LIVE mode. */
    public static CircuitBreakerDecision blocked(
            CircuitBreakerState state,
            CircuitBreakerMode mode,
            String reason,
            ResourceKey resourceKey) {
        return new CircuitBreakerDecision(false, false, state, mode, reason, resourceKey);
    }

    /** Permission granted in DRY_RUN mode, but the circuit would block in LIVE mode. */
    public static CircuitBreakerDecision dryRunWouldBlock(
            CircuitBreakerState state,
            String reason,
            ResourceKey resourceKey) {
        return new CircuitBreakerDecision(true, true, state, CircuitBreakerMode.DRY_RUN, reason, resourceKey);
    }

    /** Whether the protected call may proceed (always {@code true} in DRY_RUN). */
    public boolean isAllowed() {
        return allowed;
    }

    /** Whether the circuit would block this call if mode were LIVE. */
    public boolean isDryRunWouldBlock() {
        return dryRunWouldBlock;
    }

    /** Circuit state at decision time. */
    public CircuitBreakerState state() {
        return state;
    }

    /** Effective mode used for this decision. */
    public CircuitBreakerMode mode() {
        return mode;
    }

    /** Human-readable explanation (for example trial limit reached or circuit OPEN). */
    public String reason() {
        return reason;
    }

    /** Resource key the decision applies to. */
    public ResourceKey resourceKey() {
        return resourceKey;
    }
}
