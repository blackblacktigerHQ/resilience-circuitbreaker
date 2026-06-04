package com.blackblacktiger.circuitbreaker.examples.workflowretry.web;

import com.blackblacktiger.circuitbreaker.examples.workflowretry.simulator.WorkflowToolMode;
import com.blackblacktiger.circuitbreaker.examples.workflowretry.simulator.WorkflowToolSimulatorService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/simulator/workflows")
public class WorkflowSimulatorController {

    private final WorkflowToolSimulatorService workflowToolSimulator;

    public WorkflowSimulatorController(WorkflowToolSimulatorService workflowToolSimulator) {
        this.workflowToolSimulator = workflowToolSimulator;
    }

    @PostMapping("/tool-mode")
    public Map<String, Object> setToolMode(@RequestParam(name = "mode") String mode) {
        WorkflowToolMode toolMode = WorkflowToolMode.fromParam(mode);
        workflowToolSimulator.setMode(toolMode);
        return Map.of(
                "scope", "global-external-tool",
                "mode", toolMode.name().toLowerCase());
    }
}
