package com.blackblacktiger.circuitbreaker.store;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.time.ClockProvider;

import java.time.Duration;
import java.time.Instant;

/**
 * Shared state-store update helpers used by in-memory and Redis implementations.
 */
public final class StateStoreSupport {

    private StateStoreSupport() {
    }

    public static CircuitBreakerStateSnapshot loadSnapshot(
            CircuitBreakerStateSnapshot current,
            ResourceKey resourceKey,
            ClockProvider clockProvider) {
        Instant now = clockProvider.now();
        if (current == null) {
            current = CircuitBreakerStateSnapshot.initial(resourceKey, now);
        }
        return CircuitBreakerStateMachine.maybeTransitionFromOpen(current, now);
    }

    /**
     * Refreshes timed transitions and time-based sliding-window eviction for read paths that have config.
     */
    public static CircuitBreakerStateSnapshot refreshForRead(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            ClockProvider clockProvider) {
        Instant now = clockProvider.now();
        snapshot = CircuitBreakerStateMachine.refreshClosedWindow(snapshot, config, now);
        return CircuitBreakerStateMachine.maybeTransitionFromOpen(snapshot, now);
    }

    public static CircuitBreakerStateSnapshot applySuccessUpdate(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Duration duration,
            ClockProvider clockProvider) {
        return CircuitBreakerStateMachine.updateAfterSuccess(snapshot, config, duration, clockProvider.now());
    }

    public static CircuitBreakerStateSnapshot applyFailureUpdate(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Duration duration,
            ClockProvider clockProvider) {
        return CircuitBreakerStateMachine.updateAfterFailure(snapshot, config, duration, clockProvider.now());
    }

    public static HalfOpenTrialResult tryAcquireHalfOpenTrial(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config) {
        return CircuitBreakerStateMachine.tryAcquireHalfOpenTrial(snapshot, config);
    }

    public static CircuitBreakerStateSnapshot applyHalfOpenTrial(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config) {
        return CircuitBreakerStateMachine.acquireHalfOpenTrial(snapshot, config);
    }

    public static boolean countsAsFailure(Throwable throwable, CircuitBreakerConfig config) {
        return config.countsAsFailure(throwable);
    }
}
