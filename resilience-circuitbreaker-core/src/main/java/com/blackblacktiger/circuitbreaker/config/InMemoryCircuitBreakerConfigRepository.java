package com.blackblacktiger.circuitbreaker.config;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory configuration repository with global defaults and overrides.
 *
 * <p>Resolution order for {@link #getConfig(ResourceKey)}:
 * exact resource key override → {@link ResourceType} override → global default.
 *
 * <p>Overrides are full config templates, not partial patches. Build type overrides from
 * {@code globalDefault.toBuilder().…} when you need global values with selective changes.
 * {@link CircuitBreakerConfig#builder()} alone always starts from library {@code DEFAULT_*} constants.
 */
public final class InMemoryCircuitBreakerConfigRepository implements CircuitBreakerConfigRepository {

    private final CircuitBreakerConfig globalDefault;
    private final Map<String, CircuitBreakerConfig> resourceOverrides = new ConcurrentHashMap<>();
    private final Map<ResourceType, CircuitBreakerConfig> resourceTypeOverrides = new ConcurrentHashMap<>();

    public InMemoryCircuitBreakerConfigRepository(CircuitBreakerConfig globalDefault) {
        this.globalDefault = globalDefault == null ? CircuitBreakerConfig.globalDefaults() : globalDefault;
    }

    public static InMemoryCircuitBreakerConfigRepository withDefaults() {
        return new InMemoryCircuitBreakerConfigRepository(CircuitBreakerConfig.globalDefaults());
    }

    /**
     * Registers a config template for one exact {@link ResourceKey} (highest precedence).
     */
    public InMemoryCircuitBreakerConfigRepository registerOverride(ResourceKey resourceKey, CircuitBreakerConfig config) {
        resourceOverrides.put(resourceKey.toCanonicalString(), config.toBuilder().resourceKey(resourceKey).build());
        return this;
    }

    /**
     * Registers a config template for all resources of the given type (medium precedence).
     */
    public InMemoryCircuitBreakerConfigRepository registerTypeOverride(ResourceType resourceType, CircuitBreakerConfig config) {
        resourceTypeOverrides.put(resourceType, config);
        return this;
    }

    @Override
    public CircuitBreakerConfig getConfig(ResourceKey resourceKey) {
        CircuitBreakerConfig exact = resourceOverrides.get(resourceKey.toCanonicalString());
        if (exact != null) {
            return exact;
        }
        CircuitBreakerConfig typeOverride = resourceTypeOverrides.get(resourceKey.resourceType());
        if (typeOverride != null) {
            return typeOverride.toBuilder().resourceKey(resourceKey).build();
        }
        return globalDefault.toBuilder().resourceKey(resourceKey).build();
    }
}
