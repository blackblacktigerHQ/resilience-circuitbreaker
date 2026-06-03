package com.blackblacktiger.circuitbreaker.spring.actuator;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEvent;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventType;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Records Micrometer counters for circuit breaker events when a {@link MeterRegistry} is available.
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
        List<Tag> tags = tagsFor(event);

        switch (event.type()) {
            case CALL_BLOCKED, HALF_OPEN_TRIAL_REJECTED -> counter("circuitbreaker.calls.blocked", tags).increment();
            case CALL_SUCCESS -> counter("circuitbreaker.calls.success", tags).increment();
            case CALL_FAILURE -> counter("circuitbreaker.calls.failure", tags).increment();
            case STATE_CHANGED -> counter("circuitbreaker.state.changed", tags).increment();
            case DRY_RUN_WOULD_BLOCK -> counter("circuitbreaker.dryrun.would_block", tags).increment();
            default -> {
                // Other event types are not exported as counters.
            }
        }
    }

    static List<Tag> tagsFor(CircuitBreakerEvent event) {
        ResourceKey resourceKey = event.resourceKey();
        CircuitBreakerState state = event.newState() != null ? event.newState() : event.oldState();
        List<Tag> tags = new ArrayList<>(5);
        tags.add(Tag.of("tenantId", resourceKey.effectiveTenantId()));
        tags.add(Tag.of("resourceType", resourceKey.resourceType().name()));
        tags.add(Tag.of("resourceId", resourceKey.resourceId()));
        tags.add(Tag.of("state", state == null ? "UNKNOWN" : state.name()));
        tags.add(Tag.of("mode", event.mode().name()));
        return List.copyOf(tags);
    }

    private Counter counter(String name, List<Tag> tags) {
        String cacheKey = name + tags;
        return counters.computeIfAbsent(cacheKey, ignored -> Counter.builder(name)
                .description("Circuit breaker event counter")
                .tags(tags)
                .register(meterRegistry));
    }
}
