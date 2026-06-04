package com.blackblacktiger.circuitbreaker.examples.workflowretry.service;

import com.blackblacktiger.circuitbreaker.examples.workflowretry.simulator.WorkflowToolSimulatorService;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.spring.CircuitProtected;
import org.springframework.stereotype.Service;

@Service
public class WorkflowExecutionService {

    private final WorkflowToolSimulatorService workflowToolSimulator;

    public WorkflowExecutionService(WorkflowToolSimulatorService workflowToolSimulator) {
        this.workflowToolSimulator = workflowToolSimulator;
    }

    @CircuitProtected(
            resourceType = ResourceType.EXTERNAL_API,
            tenantId = "#tenantId",
            resourceId = "'workflow.' + #workflowId",
            fallbackMethod = "workflowDeferred")
    public String run(String tenantId, String workflowId, String payload) {
        return workflowToolSimulator.invokeExternalTool(tenantId, workflowId, payload);
    }

    public String workflowDeferred(String tenantId, String workflowId, String payload, Throwable cause) {
        return "deferred-retry:" + tenantId + "/" + workflowId + ":" + payload;
    }
}
