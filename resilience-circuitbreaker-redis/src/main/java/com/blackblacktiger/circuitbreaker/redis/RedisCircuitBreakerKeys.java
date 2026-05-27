package com.blackblacktiger.circuitbreaker.redis;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

/**
 * Formats Redis keys for circuit breaker state.
 */
public final class RedisCircuitBreakerKeys {

    public static final String KEY_PREFIX = "cb:";
    public static final String STATE_SUFFIX = ":state";

    private RedisCircuitBreakerKeys() {
    }

    /**
     * Returns key in format {@code cb:{tenantId}:{resourceType}:{resourceId}:state}.
     */
    public static String stateKey(ResourceKey resourceKey) {
        return KEY_PREFIX
                + resourceKey.effectiveTenantId()
                + ":"
                + resourceKey.resourceType().name()
                + ":"
                + resourceKey.resourceId()
                + STATE_SUFFIX;
    }
}
