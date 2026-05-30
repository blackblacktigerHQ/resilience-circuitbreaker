package com.blackblacktiger.circuitbreaker.support;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.config.InMemoryCircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.core.CircuitBreaker;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.core.DefaultCircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.store.InMemoryCircuitBreakerStateStore;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowType;

import java.time.Duration;
import java.time.Instant;

public final class CircuitBreakerTestFixtures {

    public static final Instant INITIAL_INSTANT = Instant.parse("2025-01-01T00:00:00Z");
    public static final Duration FAST_CALL_DURATION = Duration.ofMillis(1);
    public static final Duration OPEN_STATE_DURATION = Duration.ofSeconds(30);
    public static final Duration TIME_WINDOW_DURATION = Duration.ofSeconds(60);

    public static final int ABSOLUTE_FAILURE_THRESHOLD = 3;
    public static final int HIGH_MINIMUM_NUMBER_OF_CALLS = 100;
    public static final int MINIMUM_NUMBER_OF_CALLS = 5;
    public static final int FAILURE_RATE_THRESHOLD_PERCENT = 50;
    public static final int SLIDING_WINDOW_SIZE = 10;
    public static final int HALF_OPEN_SUCCESS_THRESHOLD = 2;
    public static final int HALF_OPEN_MAX_CALLS = 3;

    public static final Duration SLOW_CALL_THRESHOLD = Duration.ofMillis(100);
    public static final Duration SLOW_SUCCESS_DURATION = Duration.ofMillis(150);
    public static final Duration FAST_SUCCESS_DURATION = Duration.ofMillis(50);
    public static final int SLOW_CALL_MINIMUM_NUMBER_OF_CALLS = 3;
    public static final int SLOW_CALL_RATE_THRESHOLD_PERCENT = 50;
    public static final int SLOW_CALLS_TO_OPEN = 2;

    public static final String TENANT_ACME = "acme";
    public static final String TENANT_GLOBEX = "globex";
    public static final String RESOURCE_ID_PAYMENTS = "payments.charge";

    private CircuitBreakerTestFixtures() {
    }

    public static ResourceKey globalPaymentsKey() {
        return ResourceKey.global(ResourceType.EXTERNAL_API, RESOURCE_ID_PAYMENTS);
    }

    public static ResourceKey tenantPaymentsKey(String tenantId) {
        return ResourceKey.of(tenantId, ResourceType.EXTERNAL_API, RESOURCE_ID_PAYMENTS);
    }

    public static CircuitBreakerConfig absoluteFailureConfig() {
        return CircuitBreakerConfig.builder()
                .failureCountThreshold(ABSOLUTE_FAILURE_THRESHOLD)
                .minimumNumberOfCalls(HIGH_MINIMUM_NUMBER_OF_CALLS)
                .build();
    }

    public static CircuitBreakerConfig failureRateConfig() {
        return CircuitBreakerConfig.builder()
                .failureCountThreshold(HIGH_MINIMUM_NUMBER_OF_CALLS)
                .minimumNumberOfCalls(MINIMUM_NUMBER_OF_CALLS)
                .slidingWindowType(SlidingWindowType.COUNT_BASED)
                .slidingWindowSizeInCalls(SLIDING_WINDOW_SIZE)
                .failureRateThresholdPercentage(FAILURE_RATE_THRESHOLD_PERCENT)
                .build();
    }

    public static CircuitBreakerConfig slowCallRateConfig() {
        return CircuitBreakerConfig.builder()
                .failureCountThreshold(HIGH_MINIMUM_NUMBER_OF_CALLS)
                .minimumNumberOfCalls(SLOW_CALL_MINIMUM_NUMBER_OF_CALLS)
                .slidingWindowType(SlidingWindowType.COUNT_BASED)
                .slidingWindowSizeInCalls(SLIDING_WINDOW_SIZE)
                .slowCallThreshold(SLOW_CALL_THRESHOLD)
                .slowCallRateThresholdPercentage(SLOW_CALL_RATE_THRESHOLD_PERCENT)
                .build();
    }

    public static CircuitBreakerConfig timedTransitionConfig() {
        return CircuitBreakerConfig.builder()
                .failureCountThreshold(ABSOLUTE_FAILURE_THRESHOLD)
                .minimumNumberOfCalls(HIGH_MINIMUM_NUMBER_OF_CALLS)
                .openStateDuration(OPEN_STATE_DURATION)
                .halfOpenSuccessThresholdCount(HALF_OPEN_SUCCESS_THRESHOLD)
                .halfOpenMaxCallsCount(HALF_OPEN_MAX_CALLS)
                .build();
    }

    public static CircuitBreakerConfig dryRunConfig() {
        return CircuitBreakerConfig.builder()
                .mode(CircuitBreakerMode.DRY_RUN)
                .failureCountThreshold(ABSOLUTE_FAILURE_THRESHOLD)
                .minimumNumberOfCalls(HIGH_MINIMUM_NUMBER_OF_CALLS)
                .build();
    }

    public static CircuitBreakerConfig countBasedWindowConfig(int windowSize) {
        return CircuitBreakerConfig.builder()
                .slidingWindowType(SlidingWindowType.COUNT_BASED)
                .slidingWindowSizeInCalls(windowSize)
                .build();
    }

    public static CircuitBreakerConfig timeBasedWindowConfig() {
        return CircuitBreakerConfig.builder()
                .slidingWindowType(SlidingWindowType.TIME_BASED)
                .slidingWindowDuration(TIME_WINDOW_DURATION)
                .build();
    }

    public static TestHarness newHarness(CircuitBreakerConfig globalConfig) {
        return newHarness(globalConfig, new CapturingEventPublisher());
    }

    public static TestHarness newHarness(CircuitBreakerConfig globalConfig, CircuitBreakerEventPublisher eventPublisher) {
        TestClock clock = new TestClock(INITIAL_INSTANT);
        InMemoryCircuitBreakerConfigRepository configRepository =
                new InMemoryCircuitBreakerConfigRepository(globalConfig);
        InMemoryCircuitBreakerStateStore stateStore = new InMemoryCircuitBreakerStateStore(clock);
        DefaultCircuitBreakerRegistry registry =
                new DefaultCircuitBreakerRegistry(configRepository, stateStore, eventPublisher, clock);
        return new TestHarness(clock, configRepository, stateStore, registry, eventPublisher);
    }

    public static void recordFailures(CircuitBreaker circuitBreaker, int failureCount) {
        RuntimeException failure = new RuntimeException("test failure");
        for (int i = 0; i < failureCount; i++) {
            circuitBreaker.tryAcquirePermission();
            circuitBreaker.recordFailure(failure, FAST_CALL_DURATION);
        }
    }

    public static void recordSuccesses(CircuitBreaker circuitBreaker, int successCount) {
        for (int i = 0; i < successCount; i++) {
            circuitBreaker.tryAcquirePermission();
            circuitBreaker.recordSuccess(FAST_CALL_DURATION);
        }
    }

    public static void recordSuccess(CircuitBreaker circuitBreaker, Duration duration) {
        circuitBreaker.tryAcquirePermission();
        circuitBreaker.recordSuccess(duration);
    }

    public record TestHarness(
            TestClock clock,
            InMemoryCircuitBreakerConfigRepository configRepository,
            InMemoryCircuitBreakerStateStore stateStore,
            DefaultCircuitBreakerRegistry registry,
            CircuitBreakerEventPublisher eventPublisher) {

        public CircuitBreaker breaker(ResourceKey resourceKey) {
            return registry.get(resourceKey);
        }
    }
}
