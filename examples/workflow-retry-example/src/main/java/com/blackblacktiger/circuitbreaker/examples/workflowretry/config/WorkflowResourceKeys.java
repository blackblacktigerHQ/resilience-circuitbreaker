package com.blackblacktiger.circuitbreaker.examples.workflowretry.config;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;

/**
 * Canonical resource key patterns for workflow automation circuits.
 *
 * <p>Format: {@code {tenantId}:EXTERNAL_API:workflow.{workflowId}} — outbound tool/API calls
 * use {@link ResourceType#EXTERNAL_API}.
 */
public final class WorkflowResourceKeys {

    public static final ResourceType TYPE = ResourceType.EXTERNAL_API;
    public static final String WORKFLOW_RESOURCE_PREFIX = "workflow.";

    public static final String TENANT_ACME = "acme";
    public static final String TENANT_GLOBEX = "globex";

    public static final String WORKFLOW_ONBOARDING = "onboarding";
    public static final String WORKFLOW_INVOICE_SYNC = "invoice-sync";

    private WorkflowResourceKeys() {
    }

    public static String workflowResourceId(String workflowId) {
        return WORKFLOW_RESOURCE_PREFIX + workflowId;
    }

    public static ResourceKey key(String tenantId, String workflowId) {
        return ResourceKey.of(tenantId, TYPE, workflowResourceId(workflowId));
    }

    public static String canonicalKey(String tenantId, String workflowId) {
        return key(tenantId, workflowId).toCanonicalString();
    }
}
