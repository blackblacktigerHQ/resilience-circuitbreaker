package com.blackblacktiger.circuitbreaker.examples.workflowretry.web;

import com.blackblacktiger.circuitbreaker.examples.workflowretry.config.WorkflowResourceKeys;
import com.blackblacktiger.circuitbreaker.examples.workflowretry.service.WorkflowExecutionRequest;
import com.blackblacktiger.circuitbreaker.examples.workflowretry.service.WorkflowExecutionService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowDemoController {

    private final WorkflowExecutionService workflowExecutionService;

    public WorkflowDemoController(WorkflowExecutionService workflowExecutionService) {
        this.workflowExecutionService = workflowExecutionService;
    }

    @PostMapping("/{tenantId}/{workflowId}/run")
    public Map<String, String> run(
            @PathVariable String tenantId,
            @PathVariable String workflowId,
            @RequestBody(required = false) WorkflowExecutionRequest request) {
        String payload = request != null ? request.payload() : "";
        return Map.of(
                "result", workflowExecutionService.run(tenantId, workflowId, payload),
                "resourceKey", WorkflowResourceKeys.canonicalKey(tenantId, workflowId),
                "mode", "LIVE");
    }
}
