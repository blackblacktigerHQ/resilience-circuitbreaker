package com.blackblacktiger.circuitbreaker.core;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEvent;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventType;
import com.blackblacktiger.circuitbreaker.exception.CircuitBreakerOpenException;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.store.CircuitBreakerStateSnapshot;
import com.blackblacktiger.circuitbreaker.store.HalfOpenTrialResult;
import com.blackblacktiger.circuitbreaker.store.CircuitBreakerStateStore;
import com.blackblacktiger.circuitbreaker.store.StateStoreSupport;
import com.blackblacktiger.circuitbreaker.time.ClockProvider;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

final class DefaultCircuitBreaker implements CircuitBreaker {

    private static final String REASON_CIRCUIT_OPEN = "Circuit is OPEN";
    private static final String REASON_HALF_OPEN_LIMIT = "Half-open trial limit reached";
    private static final String REASON_CALL_ALLOWED = "Call allowed";
    private static final String REASON_HALF_OPEN_TRIAL_GRANTED = "Half-open trial granted";
    private static final String REASON_SLOW_CALL = "Slow call detected";
    private static final String REASON_CALL_SUCCEEDED = "Call succeeded";
    private static final String REASON_CALL_FAILED = "Call failed";

    private final ResourceKey resourceKey;
    private final CircuitBreakerConfigRepository configRepository;
    private final CircuitBreakerStateStore stateStore;
    private final CircuitBreakerEventPublisher eventPublisher;
    private final ClockProvider clockProvider;

    DefaultCircuitBreaker(
            ResourceKey resourceKey,
            CircuitBreakerConfigRepository configRepository,
            CircuitBreakerStateStore stateStore,
            CircuitBreakerEventPublisher eventPublisher,
            ClockProvider clockProvider) {
        this.resourceKey = resourceKey;
        this.configRepository = configRepository;
        this.stateStore = stateStore;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
    }

    @Override
    public <T> T execute(CheckedSupplier<T> supplier) {
        CircuitBreakerDecision decision = tryAcquirePermission();
        if (!decision.isAllowed()) {
            throw new CircuitBreakerOpenException(resourceKey, decision.reason());
        }
        long start = System.nanoTime();
        try {
            T result = supplier.get();
            recordSuccess(Duration.ofNanos(System.nanoTime() - start));
            return result;
        } catch (RuntimeException ex) {
            recordFailure(ex, Duration.ofNanos(System.nanoTime() - start));
            throw ex;
        } catch (Exception ex) {
            recordFailure(ex, Duration.ofNanos(System.nanoTime() - start));
            if (ex instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new RuntimeException(ex);
        }
    }

    @Override
    public void executeVoid(CheckedRunnable runnable) {
        execute(() -> {
            runnable.run();
            return null;
        });
    }

    @Override
    public CircuitBreakerDecision tryAcquirePermission() {
        CircuitBreakerConfig config = config();
        CircuitBreakerMode mode = config.mode();
        CircuitBreakerStateSnapshot snapshot = refreshSnapshot();

        if (snapshot.state() == CircuitBreakerState.OPEN) {
            if (mode == CircuitBreakerMode.DRY_RUN) {
                publishEvent(CircuitBreakerEventType.DRY_RUN_WOULD_BLOCK, snapshot, config, mode,
                        REASON_CIRCUIT_OPEN, null, null);
                return CircuitBreakerDecision.dryRunWouldBlock(snapshot.state(), REASON_CIRCUIT_OPEN, resourceKey);
            }
            publishEvent(CircuitBreakerEventType.CALL_BLOCKED, snapshot, config, mode, REASON_CIRCUIT_OPEN, null, null);
            return CircuitBreakerDecision.blocked(snapshot.state(), mode, REASON_CIRCUIT_OPEN, resourceKey);
        }

        if (snapshot.state() == CircuitBreakerState.HALF_OPEN) {
            HalfOpenTrialResult trial = stateStore.tryAcquireHalfOpenTrial(resourceKey, config);
            if (!trial.granted()) {
                if (mode == CircuitBreakerMode.DRY_RUN) {
                    publishEvent(CircuitBreakerEventType.DRY_RUN_WOULD_BLOCK, snapshot, config, mode,
                            REASON_HALF_OPEN_LIMIT, null, null);
                    publishEvent(CircuitBreakerEventType.HALF_OPEN_TRIAL_REJECTED, snapshot, config, mode,
                            REASON_HALF_OPEN_LIMIT, null, null);
                    return CircuitBreakerDecision.dryRunWouldBlock(snapshot.state(), REASON_HALF_OPEN_LIMIT, resourceKey);
                }
                publishEvent(CircuitBreakerEventType.HALF_OPEN_TRIAL_REJECTED, snapshot, config, mode,
                        REASON_HALF_OPEN_LIMIT, null, null);
                publishEvent(CircuitBreakerEventType.CALL_BLOCKED, snapshot, config, mode,
                        REASON_HALF_OPEN_LIMIT, null, null);
                return CircuitBreakerDecision.blocked(snapshot.state(), mode, REASON_HALF_OPEN_LIMIT, resourceKey);
            }
            CircuitBreakerStateSnapshot afterTrial = trial.snapshot();
            publishEvent(CircuitBreakerEventType.HALF_OPEN_TRIAL_ALLOWED, afterTrial, config, mode,
                    REASON_HALF_OPEN_TRIAL_GRANTED, null, null);
            publishEvent(CircuitBreakerEventType.CALL_ALLOWED, afterTrial, config, mode, REASON_CALL_ALLOWED, null, null);
            return CircuitBreakerDecision.allowed(afterTrial.state(), mode, resourceKey);
        }

        publishEvent(CircuitBreakerEventType.CALL_ALLOWED, snapshot, config, mode, REASON_CALL_ALLOWED, null, null);
        return CircuitBreakerDecision.allowed(snapshot.state(), mode, resourceKey);
    }

    @Override
    public void recordSuccess(Duration duration) {
        CircuitBreakerConfig config = config();
        CircuitBreakerStateSnapshot before = refreshSnapshot();
        CircuitBreakerStateSnapshot after = stateStore.updateAfterSuccess(resourceKey, config, duration);
        publishOutcomeEvents(before, after, config, null, duration, true);
        publishStateChangeIfNeeded(before, after, config);
    }

    @Override
    public void recordFailure(Throwable throwable, Duration duration) {
        CircuitBreakerConfig config = config();
        if (!config.countsAsFailure(throwable)) {
            return;
        }
        CircuitBreakerStateSnapshot before = refreshSnapshot();
        CircuitBreakerStateSnapshot after = stateStore.updateAfterFailure(resourceKey, config, throwable, duration);
        publishOutcomeEvents(before, after, config, throwable, duration, false);
        publishStateChangeIfNeeded(before, after, config);
    }

    @Override
    public ResourceKey resourceKey() {
        return resourceKey;
    }

    @Override
    public CircuitBreakerState currentState() {
        return refreshSnapshot().state();
    }

    private CircuitBreakerConfig config() {
        return configRepository.getConfig(resourceKey);
    }

    private CircuitBreakerStateSnapshot refreshSnapshot() {
        CircuitBreakerStateSnapshot snapshot = stateStore.get(resourceKey);
        return StateStoreSupport.refreshForRead(snapshot, config(), clockProvider);
    }

    private void publishOutcomeEvents(
            CircuitBreakerStateSnapshot before,
            CircuitBreakerStateSnapshot after,
            CircuitBreakerConfig config,
            Throwable throwable,
            Duration duration,
            boolean success) {
        boolean slow = duration != null && duration.compareTo(config.slowCallThreshold()) > 0;
        if (slow) {
            publishEvent(CircuitBreakerEventType.SLOW_CALL, after, config, config.mode(),
                    REASON_SLOW_CALL, duration, throwable);
        }
        if (success) {
            publishEvent(CircuitBreakerEventType.CALL_SUCCESS, after, config, config.mode(),
                    REASON_CALL_SUCCEEDED, duration, null);
        } else {
            publishEvent(CircuitBreakerEventType.CALL_FAILURE, after, config, config.mode(),
                    REASON_CALL_FAILED, duration, throwable);
        }
    }

    private void publishStateChangeIfNeeded(
            CircuitBreakerStateSnapshot before,
            CircuitBreakerStateSnapshot after,
            CircuitBreakerConfig config) {
        if (before.state() != after.state()) {
            publishEvent(CircuitBreakerEventType.STATE_CHANGED, after, config, config.mode(),
                    after.lastTransitionReason(), null, null, before.state(), after.state());
        }
    }

    private void publishEvent(
            CircuitBreakerEventType type,
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            CircuitBreakerMode mode,
            String reason,
            Duration duration,
            Throwable throwable) {
        publishEvent(type, snapshot, config, mode, reason, duration, throwable, snapshot.state(), snapshot.state());
    }

    private void publishEvent(
            CircuitBreakerEventType type,
            CircuitBreakerStateSnapshot snapshot,
            CircuitBreakerConfig config,
            CircuitBreakerMode mode,
            String reason,
            Duration duration,
            Throwable throwable,
            CircuitBreakerState oldState,
            CircuitBreakerState newState) {
        if (!config.eventPublishingEnabled()) {
            return;
        }
        try {
            CircuitBreakerEvent.Builder builder = CircuitBreakerEvent.builder(type, resourceKey)
                    .oldState(oldState)
                    .newState(newState)
                    .mode(mode)
                    .reason(reason)
                    .timestamp(clockProvider.now())
                    .failureCount(snapshot.failureCount())
                    .successCount(snapshot.successCount())
                    .slowCallCount(snapshot.slowCallCount())
                    .totalCallCount(snapshot.totalCallCount())
                    .failureRate(snapshot.failureRate())
                    .slowCallRate(snapshot.slowCallRate());
            if (duration != null) {
                builder.durationMillis(duration.toMillis());
            }
            if (throwable != null) {
                builder.exceptionClass(throwable.getClass().getName());
            }
            Map<String, String> metadata = calibrationMetadata(type, config, snapshot);
            if (!metadata.isEmpty()) {
                builder.metadata(metadata);
            }
            eventPublisher.publish(builder.build());
        } catch (Exception ignored) {
            // Event publishing must never break protected calls.
        }
    }

    private static Map<String, String> calibrationMetadata(
            CircuitBreakerEventType type,
            CircuitBreakerConfig config,
            CircuitBreakerStateSnapshot snapshot) {
        if (!includesCalibrationMetadata(type)) {
            return Map.of();
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("config.failureCountThreshold", Integer.toString(config.failureCountThreshold()));
        metadata.put("config.minimumNumberOfCalls", Integer.toString(config.minimumNumberOfCalls()));
        metadata.put("config.slidingWindowType", config.slidingWindowType().name());
        metadata.put("config.slidingWindowSizeInCalls", Integer.toString(config.slidingWindowSizeInCalls()));
        metadata.put("config.slidingWindowDurationInSecs", Long.toString(config.slidingWindowDurationInSecs()));
        metadata.put("config.failureRateThresholdPercentage",
                Integer.toString(config.failureRateThresholdPercentage()));
        metadata.put("config.slowCallThresholdInSecs", Long.toString(config.slowCallThresholdInSecs()));
        metadata.put("config.slowCallCountThreshold", Integer.toString(config.slowCallCountThreshold()));
        metadata.put("config.slowCallRateThresholdPercentage",
                Integer.toString(config.slowCallRateThresholdPercentage()));
        metadata.put("config.openStateDurationInSecs", Long.toString(config.openStateDurationInSecs()));
        metadata.put("config.halfOpenMaxCallsCount", Integer.toString(config.halfOpenMaxCallsCount()));
        metadata.put("config.halfOpenSuccessThresholdCount",
                Integer.toString(config.halfOpenSuccessThresholdCount()));
        metadata.put("snapshot.halfOpenAttemptCount", Long.toString(snapshot.halfOpenAttemptCount()));
        metadata.put("snapshot.halfOpenSuccessCount", Long.toString(snapshot.halfOpenSuccessCount()));
        if (snapshot.openUntil() != null) {
            metadata.put("snapshot.openUntil", snapshot.openUntil().toString());
        }
        return metadata;
    }

    private static boolean includesCalibrationMetadata(CircuitBreakerEventType type) {
        return switch (type) {
            case STATE_CHANGED, DRY_RUN_WOULD_BLOCK, SLOW_CALL,
                 HALF_OPEN_TRIAL_ALLOWED, HALF_OPEN_TRIAL_REJECTED -> true;
            default -> false;
        };
    }
}
