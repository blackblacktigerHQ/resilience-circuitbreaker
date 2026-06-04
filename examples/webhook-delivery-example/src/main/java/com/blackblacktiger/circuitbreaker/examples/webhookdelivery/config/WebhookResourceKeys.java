package com.blackblacktiger.circuitbreaker.examples.webhookdelivery.config;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;

/**
 * Canonical resource key patterns for webhook delivery circuits.
 *
 * <p>Format: {@code {tenantId}:EXTERNAL_API:{endpointId}} — there is no {@code WEBHOOK} resource type;
 * outbound HTTP integrations use {@link ResourceType#EXTERNAL_API}.
 */
public final class WebhookResourceKeys {

    public static final ResourceType TYPE = ResourceType.EXTERNAL_API;

    public static final String TENANT_ACME = "acme";
    public static final String TENANT_GLOBEX = "globex";

    public static final String ENDPOINT_BILLING_EVENTS = "billing-events";
    public static final String ENDPOINT_USER_SIGNUPS = "user-signups";

    private WebhookResourceKeys() {
    }

    public static ResourceKey key(String tenantId, String endpointId) {
        return ResourceKey.of(tenantId, TYPE, endpointId);
    }

    public static String canonicalKey(String tenantId, String endpointId) {
        return key(tenantId, endpointId).toCanonicalString();
    }
}
