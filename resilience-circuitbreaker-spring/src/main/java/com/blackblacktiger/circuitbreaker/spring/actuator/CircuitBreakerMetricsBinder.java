package com.blackblacktiger.circuitbreaker.spring.actuator;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;

/**
 * Exposes aggregate circuit breaker gauges from the registry.
 */
public final class CircuitBreakerMetricsBinder implements MeterBinder {

    private final CircuitBreakerRegistry registry;

    public CircuitBreakerMetricsBinder(CircuitBreakerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public void bindTo(MeterRegistry meterRegistry) {
        Gauge.builder("circuitbreaker.open.count", registry, CircuitBreakerMetricsBinder::countOpen)
                .description("Number of circuit breakers currently in OPEN state")
                .register(meterRegistry);

        Gauge.builder("circuitbreaker.half_open.count", registry, CircuitBreakerMetricsBinder::countHalfOpen)
                .description("Number of circuit breakers currently in HALF_OPEN state")
                .register(meterRegistry);

        Gauge.builder("circuitbreaker.known.count", registry, r -> r.knownResourceKeys().size())
                .description("Number of resource keys with an active circuit breaker instance")
                .register(meterRegistry);
    }

    private static double countOpen(CircuitBreakerRegistry registry) {
        return registry.currentStates().values().stream()
                .filter(state -> state == CircuitBreakerState.OPEN)
                .count();
    }

    private static double countHalfOpen(CircuitBreakerRegistry registry) {
        return registry.currentStates().values().stream()
                .filter(state -> state == CircuitBreakerState.HALF_OPEN)
                .count();
    }
}
