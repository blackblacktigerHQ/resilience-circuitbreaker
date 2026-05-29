package com.blackblacktiger.circuitbreaker.spring.actuator;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEvent;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventType;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Records Micrometer counters for circuit breaker events.
 */
public final class MicrometerCircuitBreakerEventPublisher implements CircuitBreakerEventPublisher {

    private final CircuitBreakerEventPublisher delegate;
    private final MeterRegistry meterRegistry;
    private final ConcurrentMap<String, Counter> counters = new ConcurrentHashMap<>();

    public MicrometerCircuitBreakerEventPublisher(
            CircuitBreakerEventPublisher delegate,
            MeterRegistry meterRegistry) {
        this.delegate = delegate;
        this.meterRegistry = meterRegistry;
    }

    @Override
    public void publish(CircuitBreakerEvent event) {
        delegate.publish(event);
        recordMetrics(event);
    }

    private void recordMetrics(CircuitBreakerEvent event) {
        List<Tag> tags = List.of(
                Tag.of("resource", event.resourceKey().toCanonicalString()),
                Tag.of("type", event.type().name()));

        switch (event.type()) {
            case CALL_BLOCKED, HALF_OPEN_TRIAL_REJECTED -> counter("circuitbreaker.calls.blocked", tags).increment();
            case CALL_ALLOWED, HALF_OPEN_TRIAL_ALLOWED -> counter("circuitbreaker.calls.allowed", tags).increment();
            case CALL_SUCCESS -> counter("circuitbreaker.calls.success", tags).increment();
            case CALL_FAILURE -> counter("circuitbreaker.calls.failure", tags).increment();
            case SLOW_CALL -> counter("circuitbreaker.calls.slow", tags).increment();
            case STATE_CHANGED -> {
                counter("circuitbreaker.state.transitions", tags).increment();
                if (event.newState() == com.blackblacktiger.circuitbreaker.core.CircuitBreakerState.OPEN) {
                    counter("circuitbreaker.state.opened", tags).increment();
                }
            }
            case DRY_RUN_WOULD_BLOCK -> counter("circuitbreaker.dryrun.would_block", tags).increment();
            default -> {
                // No metric for other event types.
            }
        }
    }

    private Counter counter(String name, List<Tag> tags) {
        String cacheKey = name + tags;
        return counters.computeIfAbsent(cacheKey, ignored -> Counter.builder(name)
                .description("Circuit breaker event counter")
                .tags(tags)
                .register(meterRegistry));
    }
}
