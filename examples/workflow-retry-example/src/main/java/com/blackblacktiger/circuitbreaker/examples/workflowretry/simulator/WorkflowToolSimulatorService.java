package com.blackblacktiger.circuitbreaker.examples.workflowretry.simulator;

import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Global external tool/API simulation shared by all workflow runs in this demo JVM.
 */
@Service
public class WorkflowToolSimulatorService {

    static final long SLOW_TOOL_DELAY_MILLIS = 2_500L;

    private final AtomicReference<WorkflowToolMode> globalMode = new AtomicReference<>(WorkflowToolMode.HEALTHY);

    public void setMode(WorkflowToolMode mode) {
        globalMode.set(mode);
    }

    public WorkflowToolMode getMode() {
        return globalMode.get();
    }

    public String invokeExternalTool(String tenantId, String workflowId, String payload) {
        WorkflowToolMode mode = getMode();
        return switch (mode) {
            case HEALTHY -> toolSuccess(tenantId, workflowId, payload);
            case SLOW -> invokeSlow(tenantId, workflowId, payload);
            case FAILING -> throw new RuntimeException(
                    "Simulated external tool failure for workflow " + workflowId + " (tenant " + tenantId + ")");
        };
    }

    private String invokeSlow(String tenantId, String workflowId, String payload) {
        try {
            Thread.sleep(SLOW_TOOL_DELAY_MILLIS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted during slow workflow tool simulation", ex);
        }
        return toolSuccess(tenantId, workflowId, payload);
    }

    private static String toolSuccess(String tenantId, String workflowId, String payload) {
        return "workflow-step-ok:" + tenantId + "/" + workflowId + ":" + payload;
    }
}
