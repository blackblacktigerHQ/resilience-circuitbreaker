package com.blackblacktiger.circuitbreaker.policy;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowMetrics;

import java.time.Instant;

/**
 * Default transition rules matching the library's standard circuit breaker behavior.
 */
final class DefaultCircuitBreakerTransitionPolicy implements CircuitBreakerTransitionPolicy {

    static final String REASON_OPEN_DURATION_ELAPSED = "Open state duration elapsed";
    static final String REASON_HALF_OPEN_TRIAL_FAILED = "Half-open trial failed";
    static final String REASON_HALF_OPEN_SUCCESS_THRESHOLD = "Half-open success threshold reached";
    static final String REASON_FAILURE_THRESHOLD = "Failure threshold reached";
    static final String REASON_FAILURE_RATE = "Failure rate threshold exceeded";
    static final String REASON_SLOW_CALL_COUNT = "Slow call count threshold exceeded";
    static final String REASON_SLOW_CALL_RATE = "Slow call rate threshold exceeded";

    static final DefaultCircuitBreakerTransitionPolicy INSTANCE = new DefaultCircuitBreakerTransitionPolicy();

    private DefaultCircuitBreakerTransitionPolicy() {
    }

    @Override
    public TransitionDecision evaluate(TransitionContext context) {
        if (context.config() == null) {
            if (context.currentState() == CircuitBreakerState.OPEN) {
                return evaluateOpen(context.now(), context.openUntil());
            }
            return TransitionDecision.none();
        }
        return switch (context.currentState()) {
            case CLOSED -> evaluateClosed(context.config(), context.windowMetrics());
            case OPEN -> evaluateOpen(context.now(), context.openUntil());
            case HALF_OPEN -> evaluateHalfOpen(context);
        };
    }

    private TransitionDecision evaluateClosed(CircuitBreakerConfig config, SlidingWindowMetrics metrics) {
        if (metrics.failureCalls() >= config.failureCountThreshold()) {
            return TransitionDecision.to(CircuitBreakerState.OPEN, REASON_FAILURE_THRESHOLD, false);
        }
        if (metrics.totalCalls() < config.minimumNumberOfCalls()) {
            return TransitionDecision.none();
        }
        if (metrics.failureRatePercentage() >= config.failureRateThresholdPercentage()) {
            return TransitionDecision.to(CircuitBreakerState.OPEN, REASON_FAILURE_RATE, false);
        }
        if (isSlowCallCountThresholdEnabled(config)
                && metrics.slowCalls() >= config.slowCallCountThreshold()) {
            return TransitionDecision.to(CircuitBreakerState.OPEN, REASON_SLOW_CALL_COUNT, false);
        }
        if (metrics.slowCallRatePercentage() >= config.slowCallRateThresholdPercentage()) {
            return TransitionDecision.to(CircuitBreakerState.OPEN, REASON_SLOW_CALL_RATE, false);
        }
        return TransitionDecision.none();
    }

    private TransitionDecision evaluateOpen(Instant now, Instant openUntil) {
        if (openUntil != null && !now.isBefore(openUntil)) {
            return TransitionDecision.to(CircuitBreakerState.HALF_OPEN, REASON_OPEN_DURATION_ELAPSED, false);
        }
        return TransitionDecision.none();
    }

    private TransitionDecision evaluateHalfOpen(TransitionContext context) {
        return switch (context.trigger()) {
            case AFTER_HALF_OPEN_FAILURE -> TransitionDecision.to(
                    CircuitBreakerState.OPEN, REASON_HALF_OPEN_TRIAL_FAILED, false);
            case AFTER_HALF_OPEN_SUCCESS -> {
                if (context.halfOpenSuccessCount() >= context.config().halfOpenSuccessThresholdCount()) {
                    yield TransitionDecision.to(
                            CircuitBreakerState.CLOSED, REASON_HALF_OPEN_SUCCESS_THRESHOLD, true);
                }
                yield TransitionDecision.none();
            }
            default -> TransitionDecision.none();
        };
    }

    private static boolean isSlowCallCountThresholdEnabled(CircuitBreakerConfig config) {
        return config.slowCallCountThreshold() != CircuitBreakerConfig.DEFAULT_SLOW_CALL_COUNT_THRESHOLD;
    }
}
