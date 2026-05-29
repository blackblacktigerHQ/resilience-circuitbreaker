package com.blackblacktiger.circuitbreaker.policy;

/**
 * Evaluates whether a circuit breaker should transition between lifecycle states.
 *
 * <p>Implementations receive {@link SlidingWindowMetrics} (not raw window storage) together with
 * state-specific counters and timestamps via {@link TransitionContext}.
 *
 * <p>Custom policies are not yet configurable through the public API; the library wires
 * {@link DefaultCircuitBreakerTransitionPolicy} internally by default.
 */
public interface CircuitBreakerTransitionPolicy {

    /**
     * Returns a transition decision for the supplied context.
     * Return {@link TransitionDecision#none()} when the state should remain unchanged.
     */
    TransitionDecision evaluate(TransitionContext context);
}
