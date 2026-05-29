package com.blackblacktiger.circuitbreaker.store;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.policy.CircuitBreakerTransitionPolicy;
import com.blackblacktiger.circuitbreaker.policy.TransitionPolicies;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.time.ClockProvider;

import java.time.Duration;
import java.time.Instant;

/**
 * Shared state-store update helpers used by in-memory and Redis implementations.
 */
public final class StateStoreSupport {

    private static volatile CircuitBreakerStateCoordinator coordinator =
            new CircuitBreakerStateCoordinator(TransitionPolicies.defaultPolicy());

    private StateStoreSupport() {
    }

    static void useTransitionPolicy(CircuitBreakerTransitionPolicy policy) {
        coordinator = new CircuitBreakerStateCoordinator(
                policy == null ? TransitionPolicies.defaultPolicy() : policy);
    }

    public static CircuitBreakerStateSnapshot loadSnapshot(
            CircuitBreakerStateSnapshot current,
            ResourceKey resourceKey,
            ClockProvider clockProvider) {
        Instant now = clockProvider.now();
        if (current == null) {
            current = CircuitBreakerStateSnapshot.initial(resourceKey, now);
        }
        return coordinator.maybeTransitionFromOpen(current, now);
    }

    /**
     * Refreshes timed transitions and time-based sliding-window eviction for read paths that have config.
     */
    public static CircuitBreakerStateSnapshot refreshForRead(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            ClockProvider clockProvider) {
        return coordinator.refresh(snapshot, config, clockProvider.now());
    }

    public static CircuitBreakerStateSnapshot applySuccessUpdate(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Duration duration,
            ClockProvider clockProvider) {
        return coordinator.updateAfterSuccess(snapshot, config, duration, clockProvider.now());
    }

    public static CircuitBreakerStateSnapshot applyFailureUpdate(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            Duration duration,
            ClockProvider clockProvider) {
        return coordinator.updateAfterFailure(snapshot, config, duration, clockProvider.now());
    }

    public static HalfOpenTrialResult tryAcquireHalfOpenTrial(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config) {
        return coordinator.tryAcquireHalfOpenTrial(snapshot, config);
    }

    public static CircuitBreakerStateSnapshot applyHalfOpenTrial(
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config) {
        return coordinator.acquireHalfOpenTrial(snapshot, config);
    }

    public static boolean countsAsFailure(Throwable throwable, CircuitBreakerConfig config) {
        return config.countsAsFailure(throwable);
    }
}
