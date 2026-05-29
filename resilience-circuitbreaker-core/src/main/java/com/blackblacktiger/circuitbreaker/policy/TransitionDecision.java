package com.blackblacktiger.circuitbreaker.policy;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;

/**
 * Result of evaluating a {@link CircuitBreakerTransitionPolicy}.
 *
 * @param shouldTransition whether the circuit should move to {@code targetState}
 * @param targetState      destination state when transitioning
 * @param reason           human-readable transition reason for events and snapshots
 * @param resetWindow      whether sliding-window state should be cleared on transition
 */
public record TransitionDecision(
        boolean shouldTransition,
        CircuitBreakerState targetState,
        String reason,
        boolean resetWindow) {

    public static TransitionDecision none() {
        return new TransitionDecision(false, null, "", false);
    }

    public static TransitionDecision to(
            CircuitBreakerState targetState,
            String reason,
            boolean resetWindow) {
        return new TransitionDecision(true, targetState, reason, resetWindow);
    }
}
