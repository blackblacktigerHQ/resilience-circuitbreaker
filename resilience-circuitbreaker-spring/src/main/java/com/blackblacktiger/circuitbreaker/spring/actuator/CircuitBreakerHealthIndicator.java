package com.blackblacktiger.circuitbreaker.spring.actuator;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Reports DEGRADED when any known circuit is OPEN; otherwise UP with per-resource state details.
 */
public final class CircuitBreakerHealthIndicator implements HealthIndicator {

    static final org.springframework.boot.actuate.health.Status DEGRADED =
            new org.springframework.boot.actuate.health.Status("DEGRADED", "One or more circuits are OPEN");

    private final CircuitBreakerRegistry registry;

    public CircuitBreakerHealthIndicator(CircuitBreakerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Health health() {
        Map<ResourceKey, CircuitBreakerState> states = registry.currentStates();
        if (states.isEmpty()) {
            return Health.up().withDetail("knownResources", 0).build();
        }

        List<String> openCircuits = states.entrySet().stream()
                .filter(entry -> entry.getValue() == CircuitBreakerState.OPEN)
                .map(entry -> entry.getKey().toCanonicalString())
                .sorted()
                .toList();

        Map<String, String> stateByResource = states.entrySet().stream()
                .collect(Collectors.toMap(
                        entry -> entry.getKey().toCanonicalString(),
                        entry -> entry.getValue().name(),
                        (first, second) -> first,
                        TreeMap::new));

        Health.Builder builder = openCircuits.isEmpty() ? Health.up() : Health.status(DEGRADED);
        return builder
                .withDetail("knownResources", states.size())
                .withDetail("openCount", openCircuits.size())
                .withDetail("openCircuits", openCircuits)
                .withDetail("states", stateByResource)
                .build();
    }
}
