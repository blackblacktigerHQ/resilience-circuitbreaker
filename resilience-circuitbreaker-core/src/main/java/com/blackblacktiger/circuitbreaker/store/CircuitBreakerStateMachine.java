package com.blackblacktiger.circuitbreaker.store;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowMetrics;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowSnapshot;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowSupport;

import java.time.Duration;
import java.time.Instant;

final class CircuitBreakerStateMachine {

    static final String REASON_OPEN_DURATION_ELAPSED = "Open state duration elapsed";
    static final String REASON_HALF_OPEN_TRIAL_FAILED = "Half-open trial failed";
    static final String REASON_HALF_OPEN_SUCCESS_THRESHOLD = "Half-open success threshold reached";
    static final String REASON_FAILURE_THRESHOLD = "Failure threshold reached";
    static final String REASON_FAILURE_RATE = "Failure rate threshold exceeded";
    static final String REASON_SLOW_CALL_RATE = "Slow call rate threshold exceeded";

    private CircuitBreakerStateMachine() {
    }

    static CircuitBreakerStateSnapshot maybeTransitionFromOpen(CircuitBreakerStateSnapshot snapshot, Instant now) {
        if (snapshot.state() != CircuitBreakerState.OPEN) {
            return snapshot;
        }
        if (snapshot.openUntil() != null && !now.isBefore(snapshot.openUntil())) {
            return transition(snapshot, CircuitBreakerState.HALF_OPEN, now, null, REASON_OPEN_DURATION_ELAPSED, false);
        }
        return snapshot;
    }

    static CircuitBreakerStateSnapshot refreshClosedWindow(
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

    static CircuitBreakerStateSnapshot updateAfterSuccess(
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

    static CircuitBreakerStateSnapshot updateAfterFailure(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Duration duration,
            Instant now) {
        boolean slow = isSlowCall(duration, config);
        return switch (snapshot.state()) {
            case CLOSED -> updateClosedAfterOutcome(snapshot, config, now, false, slow);
            case HALF_OPEN -> transition(snapshot, CircuitBreakerState.OPEN, now,
                    now.plus(config.openStateDuration()), REASON_HALF_OPEN_TRIAL_FAILED, false);
            case OPEN -> snapshot;
        };
    }

    static HalfOpenTrialResult tryAcquireHalfOpenTrial(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config) {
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

    static CircuitBreakerStateSnapshot acquireHalfOpenTrial(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config) {
        return tryAcquireHalfOpenTrial(snapshot, config).snapshot();
    }

    private static CircuitBreakerStateSnapshot updateClosedAfterOutcome(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Instant now,
            boolean success,
            boolean slow) {
        SlidingWindowSnapshot updatedWindow = SlidingWindowSupport.recordClosedCall(
                snapshot.slidingWindow(), now, success, slow, config);
        CircuitBreakerStateSnapshot updated = applyWindowMetrics(snapshot, updatedWindow, config, now);

        if (shouldOpenFromClosed(updated, config)) {
            return transition(updated, CircuitBreakerState.OPEN, now,
                    now.plus(config.openStateDuration()), openReason(updated, config), false);
        }
        return updated;
    }

    private static CircuitBreakerStateSnapshot applyWindowMetrics(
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

    private static CircuitBreakerStateSnapshot updateHalfOpenAfterSuccess(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Instant now) {
        long successCount = snapshot.halfOpenSuccessCount() + 1;
        CircuitBreakerStateSnapshot updated = snapshot.toBuilder()
                .halfOpenSuccessCount(successCount)
                .build();

        if (successCount >= config.halfOpenSuccessThresholdCount()) {
            CircuitBreakerStateSnapshot closed = transition(
                    updated, CircuitBreakerState.CLOSED, now, null, REASON_HALF_OPEN_SUCCESS_THRESHOLD, true);
            return closed.toBuilder()
                    .slidingWindow(SlidingWindowSupport.reset(config))
                    .build();
        }
        return updated;
    }

    private static boolean shouldOpenFromClosed(CircuitBreakerStateSnapshot snapshot, CircuitBreakerConfig config) {
        if (snapshot.failureCount() >= config.failureThresholdCount()) {
            return true;
        }
        if (snapshot.totalCallCount() < config.minimumNumberOfCalls()) {
            return false;
        }
        if (snapshot.failureRate() >= config.failureRateThresholdPercent()) {
            return true;
        }
        return snapshot.slowCallRate() >= config.slowCallRateThresholdPercent();
    }

    private static String openReason(CircuitBreakerStateSnapshot snapshot, CircuitBreakerConfig config) {
        if (snapshot.failureCount() >= config.failureThresholdCount()) {
            return REASON_FAILURE_THRESHOLD;
        }
        if (snapshot.failureRate() >= config.failureRateThresholdPercent()) {
            return REASON_FAILURE_RATE;
        }
        return REASON_SLOW_CALL_RATE;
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

    private static boolean isSlowCall(Duration duration, CircuitBreakerConfig config) {
        return duration != null && duration.compareTo(config.slowCallThreshold()) > 0;
    }
}
