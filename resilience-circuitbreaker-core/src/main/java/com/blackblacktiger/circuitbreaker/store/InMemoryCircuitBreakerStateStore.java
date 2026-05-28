package com.blackblacktiger.circuitbreaker.store;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.time.ClockProvider;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

/**
 * Thread-safe in-memory circuit breaker state store for local, dev, and test usage.
 */
public final class InMemoryCircuitBreakerStateStore implements CircuitBreakerStateStore {

    private final Map<String, CircuitBreakerStateSnapshot> snapshots = new ConcurrentHashMap<>();
    private final ClockProvider clockProvider;

    public InMemoryCircuitBreakerStateStore() {
        this(ClockProvider.systemUtc());
    }

    public InMemoryCircuitBreakerStateStore(ClockProvider clockProvider) {
        this.clockProvider = clockProvider;
    }

    @Override
    public CircuitBreakerStateSnapshot get(ResourceKey resourceKey) {
        String key = resourceKey.toCanonicalString();
        return snapshots.compute(key, (ignored, current) ->
                StateStoreSupport.loadSnapshot(current, resourceKey, clockProvider));
    }

    @Override
    public CircuitBreakerStateSnapshot updateAfterSuccess(
            ResourceKey resourceKey,
            CircuitBreakerConfig config,
            Duration duration) {
        return update(resourceKey, snapshot ->
                StateStoreSupport.applySuccessUpdate(snapshot, config, duration, clockProvider));
    }

    @Override
    public CircuitBreakerStateSnapshot updateAfterFailure(
            ResourceKey resourceKey,
            CircuitBreakerConfig config,
            Throwable throwable,
            Duration duration) {
        if (!StateStoreSupport.countsAsFailure(throwable, config)) {
            return get(resourceKey);
        }
        return update(resourceKey, snapshot ->
                StateStoreSupport.applyFailureUpdate(snapshot, config, duration, clockProvider));
    }

    @Override
    public CircuitBreakerStateSnapshot acquireHalfOpenTrial(ResourceKey resourceKey, CircuitBreakerConfig config) {
        return tryAcquireHalfOpenTrial(resourceKey, config).snapshot();
    }

    @Override
    public HalfOpenTrialResult tryAcquireHalfOpenTrial(ResourceKey resourceKey, CircuitBreakerConfig config) {
        String key = resourceKey.toCanonicalString();
        AtomicReference<HalfOpenTrialResult> result = new AtomicReference<>();
        snapshots.compute(key, (ignored, current) -> {
            CircuitBreakerStateSnapshot loaded =
                    StateStoreSupport.loadSnapshot(current, resourceKey, clockProvider);
            HalfOpenTrialResult trial = StateStoreSupport.tryAcquireHalfOpenTrial(loaded, config);
            result.set(trial);
            return trial.snapshot();
        });
        HalfOpenTrialResult trialResult = result.get();
        if (trialResult != null) {
            return trialResult;
        }
        CircuitBreakerStateSnapshot loaded = get(resourceKey);
        return StateStoreSupport.tryAcquireHalfOpenTrial(loaded, config);
    }

    private CircuitBreakerStateSnapshot update(ResourceKey resourceKey, UnaryOperator<CircuitBreakerStateSnapshot> updater) {
        String key = resourceKey.toCanonicalString();
        snapshots.computeIfAbsent(key, ignored ->
                CircuitBreakerStateSnapshot.initial(resourceKey, clockProvider.now()));
        return snapshots.compute(key, (ignored, current) -> updater.apply(current));
    }
}
