package com.blackblacktiger.circuitbreaker.core;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.store.CircuitBreakerStateStore;
import com.blackblacktiger.circuitbreaker.time.ClockProvider;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Default registry returning one circuit breaker instance per resource key.
 */
public final class DefaultCircuitBreakerRegistry implements CircuitBreakerRegistry {

    private final CircuitBreakerConfigRepository configRepository;
    private final CircuitBreakerStateStore stateStore;
    private final CircuitBreakerEventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final Map<String, CircuitBreaker> circuitBreakers = new ConcurrentHashMap<>();

    public DefaultCircuitBreakerRegistry(
            CircuitBreakerConfigRepository configRepository,
            CircuitBreakerStateStore stateStore,
            CircuitBreakerEventPublisher eventPublisher) {
        this(configRepository, stateStore, eventPublisher, ClockProvider.systemUtc());
    }

    public DefaultCircuitBreakerRegistry(
            CircuitBreakerConfigRepository configRepository,
            CircuitBreakerStateStore stateStore,
            CircuitBreakerEventPublisher eventPublisher,
            ClockProvider clockProvider) {
        this.configRepository = configRepository;
        this.stateStore = stateStore;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
    }

    @Override
    public CircuitBreaker get(ResourceKey resourceKey) {
        return circuitBreakers.computeIfAbsent(
                resourceKey.toCanonicalString(),
                key -> new DefaultCircuitBreaker(
                        resourceKey, configRepository, stateStore, eventPublisher, clockProvider));
    }
}
