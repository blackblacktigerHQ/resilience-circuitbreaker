package com.blackblacktiger.circuitbreaker.examples.llmprovider.web;

import com.blackblacktiger.circuitbreaker.examples.llmprovider.client.LlmSimulatorMode;
import com.blackblacktiger.circuitbreaker.examples.llmprovider.client.SimulatedLlmClient;
import com.blackblacktiger.circuitbreaker.examples.llmprovider.service.LlmCalibrationService;
import com.blackblacktiger.circuitbreaker.examples.llmprovider.service.LlmGenerationService;
import com.blackblacktiger.circuitbreaker.examples.llmprovider.service.LlmPromptRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class LlmDemoController {

    private static final String OPENAI_RESOURCE_ID = "openai.generate";

    private final SimulatedLlmClient llmClient;
    private final LlmGenerationService generationService;
    private final LlmCalibrationService calibrationService;

    public LlmDemoController(
            SimulatedLlmClient llmClient,
            LlmGenerationService generationService,
            LlmCalibrationService calibrationService) {
        this.llmClient = llmClient;
        this.generationService = generationService;
        this.calibrationService = calibrationService;
    }

    @PostMapping("/llm/{tenantId}/generate")
    public Map<String, String> generate(
            @PathVariable String tenantId,
            @Valid @RequestBody LlmPromptRequest request) {
        return Map.of(
                "result", generationService.generate(tenantId, request.prompt()),
                "resourceKey", tenantId + ":EXTERNAL_API:" + OPENAI_RESOURCE_ID);
    }

    @PostMapping("/llm/{tenantId}/generate/calibrate")
    public Map<String, String> calibrate(
            @PathVariable String tenantId,
            @Valid @RequestBody LlmPromptRequest request) {
        return Map.of(
                "result", calibrationService.calibrate(tenantId, request.prompt()),
                "resourceKey", tenantId + ":EXTERNAL_API:" + OPENAI_RESOURCE_ID,
                "mode", "DRY_RUN");
    }

    @PostMapping("/simulator/llm/mode")
    public Map<String, Object> setSimulatorMode(@RequestParam(name = "mode") String mode) {
        LlmSimulatorMode simulatorMode = LlmSimulatorMode.from(mode);
        llmClient.setMode(simulatorMode);
        return Map.of(
                "mode", simulatorMode.name(),
                "hint", switch (simulatorMode) {
                    case HEALTHY -> "Fast responses (~instant)";
                    case SLOW -> "Each call sleeps 2500ms (above 1s slow-call threshold)";
                    case FAILING -> "Each call throws (failure-count threshold is 100)";
                });
    }
}
