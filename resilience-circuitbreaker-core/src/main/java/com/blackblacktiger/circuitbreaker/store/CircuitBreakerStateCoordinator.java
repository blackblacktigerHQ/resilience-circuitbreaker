package com.blackblacktiger.circuitbreaker.store;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.policy.CircuitBreakerTransitionPolicy;
import com.blackblacktiger.circuitbreaker.policy.TransitionContext;
import com.blackblacktiger.circuitbreaker.policy.TransitionDecision;
import com.blackblacktiger.circuitbreaker.policy.TransitionTrigger;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowMetrics;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowSnapshot;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowSupport;

import java.time.Duration;
import java.time.Instant;

/**
 * Coordinates sliding-window maintenance, transition policy evaluation, and snapshot updates.
 */
final class CircuitBreakerStateCoordinator {

    private final CircuitBreakerTransitionPolicy transitionPolicy;

    CircuitBreakerStateCoordinator(CircuitBreakerTransitionPolicy transitionPolicy) {
        this.transitionPolicy = transitionPolicy;
    }

    CircuitBreakerStateSnapshot maybeTransitionFromOpen(CircuitBreakerStateSnapshot snapshot, Instant now) {
        if (snapshot.state() != CircuitBreakerState.OPEN) {
            return snapshot;
        }
        TransitionDecision decision = transitionPolicy.evaluate(new TransitionContext(
                snapshot.state(),
                null,
                SlidingWindowMetrics.empty(),
                snapshot.halfOpenAttemptCount(),
                snapshot.halfOpenSuccessCount(),
                now,
                snapshot.openUntil(),
                TransitionTrigger.ON_REFRESH));
        return applyDecision(snapshot, decision, now, null);
    }

    CircuitBreakerStateSnapshot refresh(CircuitBreakerStateSnapshot snapshot, CircuitBreakerConfig config, Instant now) {
        snapshot = refreshClosedWindow(snapshot, config, now);
        return maybeTransitionFromOpen(snapshot, now);
    }

    CircuitBreakerStateSnapshot updateAfterSuccess(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Duration duration,
            Instant now) {
        boolean slow = isSlowCall(duration, config);
        return switch (snapshot.state()) {
            case CLOSED -> updateClosedAfterOutcome(snapshot, config, now, true, slow);
            case HALF_OPEN -> updateHalfOpenAfterSuccess(snapshot, config, now);
            case OPEN -> snapshot;
        };
    }

    CircuitBreakerStateSnapshot updateAfterFailure(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Duration duration,
            Instant now) {
        boolean slow = isSlowCall(duration, config);
        return switch (snapshot.state()) {
            case CLOSED -> updateClosedAfterOutcome(snapshot, config, now, false, slow);
            case HALF_OPEN -> applyDecision(
                    snapshot,
                    transitionPolicy.evaluate(halfOpenContext(
                            snapshot, config, SlidingWindowMetrics.empty(), now, TransitionTrigger.AFTER_HALF_OPEN_FAILURE)),
                    now,
                    config);
            case OPEN -> snapshot;
        };
    }

    HalfOpenTrialResult tryAcquireHalfOpenTrial(CircuitBreakerStateSnapshot snapshot, CircuitBreakerConfig config) {
        if (snapshot.state() != CircuitBreakerState.HALF_OPEN) {
            return new HalfOpenTrialResult(false, snapshot);
        }
        if (snapshot.halfOpenAttemptCount() >= config.halfOpenMaxCallsCount()) {
            return new HalfOpenTrialResult(false, snapshot);
        }
        CircuitBreakerStateSnapshot updated = snapshot.toBuilder()
                .halfOpenAttemptCount(snapshot.halfOpenAttemptCount() + 1)
                .build();
        return new HalfOpenTrialResult(true, updated);
    }

    CircuitBreakerStateSnapshot acquireHalfOpenTrial(CircuitBreakerStateSnapshot snapshot, CircuitBreakerConfig config) {
        return tryAcquireHalfOpenTrial(snapshot, config).snapshot();
    }

    private CircuitBreakerStateSnapshot refreshClosedWindow(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Instant now) {
        if (snapshot.state() != CircuitBreakerState.CLOSED) {
            return snapshot;
        }
        SlidingWindowSnapshot refreshedWindow =
                SlidingWindowSupport.refreshTimeBasedWindow(snapshot.slidingWindow(), now, config);
        if (refreshedWindow == snapshot.slidingWindow()) {
            return snapshot;
        }
        return applyWindowMetrics(snapshot, refreshedWindow, config, now);
    }

    private CircuitBreakerStateSnapshot updateClosedAfterOutcome(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Instant now,
            boolean success,
            boolean slow) {
        SlidingWindowSnapshot updatedWindow = SlidingWindowSupport.recordClosedCall(
                snapshot.slidingWindow(), now, success, slow, config);
        CircuitBreakerStateSnapshot updated = applyWindowMetrics(snapshot, updatedWindow, config, now);
        SlidingWindowMetrics metrics = SlidingWindowSupport.metrics(updatedWindow, now, config);
        TransitionDecision decision = transitionPolicy.evaluate(closedOrOpenContext(
                updated, config, metrics, now, TransitionTrigger.AFTER_CLOSED_CALL));
        return applyDecision(updated, decision, now, config);
    }

    private CircuitBreakerStateSnapshot updateHalfOpenAfterSuccess(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Instant now) {
        long successCount = snapshot.halfOpenSuccessCount() + 1;
        CircuitBreakerStateSnapshot updated = snapshot.toBuilder()
                .halfOpenSuccessCount(successCount)
                .build();
        TransitionDecision decision = transitionPolicy.evaluate(halfOpenContext(
                updated, config, SlidingWindowMetrics.empty(), now, TransitionTrigger.AFTER_HALF_OPEN_SUCCESS));
        return applyDecision(updated, decision, now, config);
    }

    private CircuitBreakerStateSnapshot applyWindowMetrics(
            CircuitBreakerStateSnapshot snapshot,
            SlidingWindowSnapshot window,
            CircuitBreakerConfig config,
            Instant now) {
        SlidingWindowMetrics metrics = SlidingWindowSupport.metrics(window, now, config);
        return snapshot.toBuilder()
                .slidingWindow(window)
                .failureCount(metrics.failureCalls())
                .successCount(metrics.successCalls())
                .slowCallCount(metrics.slowCalls())
                .totalCallCount(metrics.totalCalls())
                .build();
    }

    private CircuitBreakerStateSnapshot applyDecision(
            CircuitBreakerStateSnapshot snapshot,
            TransitionDecision decision,
            Instant now,
            CircuitBreakerConfig config) {
        if (!decision.shouldTransition()) {
            return snapshot;
        }
        Instant openUntil = null;
        if (decision.targetState() == CircuitBreakerState.OPEN) {
            if (config == null) {
                throw new IllegalStateException("config is required when opening the circuit");
            }
            openUntil = now.plus(config.openStateDuration());
        }
        CircuitBreakerStateSnapshot transitioned = transition(
                snapshot,
                decision.targetState(),
                now,
                openUntil,
                decision.reason(),
                decision.resetWindow());
        if (decision.resetWindow() && decision.targetState() == CircuitBreakerState.CLOSED) {
            return transitioned.toBuilder()
                    .slidingWindow(SlidingWindowSupport.reset(config))
                    .build();
        }
        return transitioned;
    }

    private static CircuitBreakerStateSnapshot transition(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerState newState,
            Instant now,
            Instant openUntil,
            String reason,
            boolean resetWindow) {
        CircuitBreakerStateSnapshot.Builder builder = snapshot.toBuilder()
                .state(newState)
                .stateChangedAt(now)
                .openUntil(openUntil)
                .lastTransitionReason(reason);

        if (newState == CircuitBreakerState.HALF_OPEN) {
            builder.halfOpenAttemptCount(0)
                    .halfOpenSuccessCount(0);
        }
        if (newState == CircuitBreakerState.CLOSED && resetWindow) {
            builder.failureCount(0)
                    .successCount(0)
                    .slowCallCount(0)
                    .totalCallCount(0)
                    .halfOpenAttemptCount(0)
                    .halfOpenSuccessCount(0)
                    .slidingWindow(null);
        }
        return builder.build();
    }

    private static TransitionContext closedOrOpenContext(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            SlidingWindowMetrics metrics,
            Instant now,
            TransitionTrigger trigger) {
        return new TransitionContext(
                snapshot.state(),
                config,
                metrics,
                snapshot.halfOpenAttemptCount(),
                snapshot.halfOpenSuccessCount(),
                now,
                snapshot.openUntil(),
                trigger);
    }

    private static TransitionContext halfOpenContext(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            SlidingWindowMetrics metrics,
            Instant now,
            TransitionTrigger trigger) {
        return new TransitionContext(
                snapshot.state(),
                config,
                metrics,
                snapshot.halfOpenAttemptCount(),
                snapshot.halfOpenSuccessCount(),
                now,
                snapshot.openUntil(),
                trigger);
    }

    private static boolean isSlowCall(Duration duration, CircuitBreakerConfig config) {
        return duration != null && duration.compareTo(config.slowCallThreshold()) > 0;
    }
}
