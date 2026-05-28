package com.blackblacktiger.circuitbreaker.store;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;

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
            return transition(snapshot, CircuitBreakerState.HALF_OPEN, now, null, REASON_OPEN_DURATION_ELAPSED, true);
        }
        return snapshot;
    }

    static CircuitBreakerStateSnapshot updateAfterSuccess(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Duration duration,
            Instant now) {
        boolean slow = isSlowCall(duration, config);
        return switch (snapshot.state()) {
            case CLOSED -> updateClosedAfterOutcome(snapshot, config, now, true, slow);
            case HALF_OPEN -> updateHalfOpenAfterSuccess(snapshot, config, now, slow);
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
                    now.plus(config.openStateDuration()), REASON_HALF_OPEN_TRIAL_FAILED, true);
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

    static boolean canAcquireHalfOpenTrial(CircuitBreakerStateSnapshot snapshot, CircuitBreakerConfig config) {
        return snapshot.state() == CircuitBreakerState.HALF_OPEN
                && snapshot.halfOpenAttemptCount() < config.halfOpenMaxCallsCount();
    }

    private static CircuitBreakerStateSnapshot updateClosedAfterOutcome(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Instant now,
            boolean success,
            boolean slow) {
        SlidingWindowUpdate windowUpdate = recordSlidingWindow(snapshot, config, success, slow);
        CircuitBreakerStateSnapshot updated = snapshot.toBuilder()
                .failureCount(windowUpdate.failureCount)
                .successCount(windowUpdate.successCount)
                .slowCallCount(windowUpdate.slowCallCount)
                .totalCallCount(windowUpdate.totalCallCount)
                .slidingWindowOutcomes(windowUpdate.outcomes)
                .slidingWindowSlowFlags(windowUpdate.slowFlags)
                .slidingWindowIndex(windowUpdate.index)
                .slidingWindowFilled(windowUpdate.filled)
                .build();

        if (shouldOpenFromClosed(updated, config)) {
            return transition(updated, CircuitBreakerState.OPEN, now,
                    now.plus(config.openStateDuration()), openReason(updated, config), true);
        }
        return updated;
    }

    private static CircuitBreakerStateSnapshot updateHalfOpenAfterSuccess(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Instant now,
            boolean slow) {
        long successCount = snapshot.halfOpenSuccessCount() + 1;
        CircuitBreakerStateSnapshot updated = snapshot.toBuilder()
                .halfOpenSuccessCount(successCount)
                .successCount(snapshot.successCount() + 1)
                .totalCallCount(snapshot.totalCallCount() + 1)
                .slowCallCount(snapshot.slowCallCount() + (slow ? 1 : 0))
                .build();

        if (successCount >= config.halfOpenSuccessThresholdCount()) {
            return transition(updated, CircuitBreakerState.CLOSED, now, null, REASON_HALF_OPEN_SUCCESS_THRESHOLD, true);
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
                    .slidingWindowOutcomes(new boolean[Math.max(snapshot.slidingWindowOutcomes().length, 0)])
                    .slidingWindowSlowFlags(new boolean[Math.max(snapshot.slidingWindowSlowFlags().length, 0)])
                    .slidingWindowIndex(0)
                    .slidingWindowFilled(0);
        }
        return builder.build();
    }

    private static boolean isSlowCall(Duration duration, CircuitBreakerConfig config) {
        return duration != null && duration.compareTo(config.slowCallThreshold()) > 0;
    }

    private static SlidingWindowUpdate recordSlidingWindow(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            boolean success,
            boolean slow) {
        int windowSize = Math.max(config.slidingWindowSizeInCalls(), 1);
        boolean[] outcomes = snapshot.slidingWindowOutcomes();
        boolean[] slowFlags = snapshot.slidingWindowSlowFlags();
        if (outcomes.length != windowSize) {
            outcomes = new boolean[windowSize];
            slowFlags = new boolean[windowSize];
        } else {
            outcomes = outcomes.clone();
            slowFlags = slowFlags.clone();
        }

        int index = snapshot.slidingWindowIndex();
        int filled = snapshot.slidingWindowFilled();
        long failureCount = snapshot.failureCount();
        long successCount = snapshot.successCount();
        long slowCallCount = snapshot.slowCallCount();
        long totalCallCount = snapshot.totalCallCount();

        if (filled >= windowSize) {
            if (outcomes[index]) {
                successCount--;
            } else {
                failureCount--;
            }
            if (slowFlags[index]) {
                slowCallCount--;
            }
            totalCallCount--;
        } else {
            filled++;
        }

        outcomes[index] = success;
        slowFlags[index] = slow;
        if (success) {
            successCount++;
        } else {
            failureCount++;
        }
        if (slow) {
            slowCallCount++;
        }
        totalCallCount++;

        int nextIndex = (index + 1) % windowSize;
        return new SlidingWindowUpdate(
                outcomes, slowFlags, nextIndex, filled, failureCount, successCount, slowCallCount, totalCallCount);
    }

    private record SlidingWindowUpdate(
            boolean[] outcomes,
            boolean[] slowFlags,
            int index,
            int filled,
            long failureCount,
            long successCount,
            long slowCallCount,
            long totalCallCount) {
    }
}
