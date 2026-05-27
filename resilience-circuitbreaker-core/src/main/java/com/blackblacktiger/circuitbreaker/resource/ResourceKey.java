package com.blackblacktiger.circuitbreaker.resource;

import java.util.Objects;

/**
 * Immutable identity for a resource-level circuit breaker.
 * Format: {@code {tenantId}:{resourceType}:{resourceId}}
 */
public final class ResourceKey {

    public static final String GLOBAL_TENANT = "GLOBAL";

    private final String tenantId;
    private final ResourceType resourceType;
    private final String resourceId;
    private final String canonicalKey;

    private ResourceKey(String tenantId, ResourceType resourceType, String resourceId) {
        this.tenantId = normalizeTenantId(tenantId);
        this.resourceType = Objects.requireNonNull(resourceType, "resourceType must not be null");
        this.resourceId = requireNonBlank(resourceId, "resourceId");
        String effectiveTenantId = this.tenantId == null ? GLOBAL_TENANT : this.tenantId;
        this.canonicalKey = effectiveTenantId + ":" + this.resourceType.name() + ":" + this.resourceId;
    }

    /**
     * Creates a resource key with an explicit tenant identifier.
     */
    public static ResourceKey of(String tenantId, ResourceType resourceType, String resourceId) {
        return new ResourceKey(tenantId, resourceType, resourceId);
    }

    /**
     * Creates a global (non-tenant) resource key.
     */
    public static ResourceKey global(ResourceType resourceType, String resourceId) {
        return new ResourceKey(null, resourceType, resourceId);
    }

    /**
     * Parses a canonical key string in the form {@code tenant:type:id}.
     */
    public static ResourceKey parse(String canonicalKey) {
        Objects.requireNonNull(canonicalKey, "canonicalKey must not be null");
        String[] parts = canonicalKey.split(":", 3);
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid resource key format: " + canonicalKey);
        }
        String tenant = GLOBAL_TENANT.equals(parts[0]) ? null : normalizeTenantId(parts[0]);
        ResourceType type = ResourceType.valueOf(parts[1]);
        return new ResourceKey(tenant, type, parts[2]);
    }

    public String tenantId() {
        return tenantId;
    }

    public ResourceType resourceType() {
        return resourceType;
    }

    public String resourceId() {
        return resourceId;
    }

    /**
     * Returns the canonical string representation used for identity and Redis keys.
     */
    public String toCanonicalString() {
        return canonicalKey;
    }

    /**
     * Returns the effective tenant id, using {@link #GLOBAL_TENANT} when absent.
     */
    public String effectiveTenantId() {
        return tenantId == null ? GLOBAL_TENANT : tenantId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ResourceKey that)) {
            return false;
        }
        return canonicalKey.equals(that.canonicalKey);
    }

    @Override
    public int hashCode() {
        return canonicalKey.hashCode();
    }

    @Override
    public String toString() {
        return canonicalKey;
    }

    private static String normalizeTenantId(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            return null;
        }
        return tenantId.trim();
    }

    private static String requireNonBlank(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }
}
