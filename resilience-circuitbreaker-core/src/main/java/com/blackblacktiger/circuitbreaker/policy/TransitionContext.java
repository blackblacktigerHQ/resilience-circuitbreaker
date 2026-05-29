package com.blackblacktiger.circuitbreaker.policy;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowMetrics;

import java.time.Instant;

/**
 * Read-only input for {@link CircuitBreakerTransitionPolicy#evaluate(TransitionContext)}.
 *
 * @param currentState          lifecycle state at evaluation time
 * @param config                effective circuit breaker configuration
 * @param windowMetrics         aggregated sliding-window metrics while {@code CLOSED}
 * @param halfOpenAttemptCount  trial calls attempted while {@code HALF_OPEN}
 * @param halfOpenSuccessCount  successful trial calls while {@code HALF_OPEN}
 * @param now                   current timestamp
 * @param openUntil             while {@code OPEN}, instant after which HALF_OPEN may begin
 * @param trigger               why the policy is being evaluated
 */
public record TransitionContext(
        CircuitBreakerState currentState,
        CircuitBreakerConfig config,
        SlidingWindowMetrics windowMetrics,
        long halfOpenAttemptCount,
        long halfOpenSuccessCount,
        Instant now,
        Instant openUntil,
        TransitionTrigger trigger) {
}
