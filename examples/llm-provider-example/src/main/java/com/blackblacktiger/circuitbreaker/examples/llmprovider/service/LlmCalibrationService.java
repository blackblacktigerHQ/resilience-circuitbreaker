package com.blackblacktiger.circuitbreaker.examples.llmprovider.service;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.examples.llmprovider.client.SimulatedLlmClient;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.spring.CircuitProtected;
import org.springframework.stereotype.Service;

/**
 * DRY_RUN calibration for the same resource key as {@link LlmGenerationService}.
 * State transitions and slow-call metrics are recorded; calls are never blocked.
 */
@Service
public class LlmCalibrationService {

    private final SimulatedLlmClient llmClient;

    public LlmCalibrationService(SimulatedLlmClient llmClient) {
        this.llmClient = llmClient;
    }

    @CircuitProtected(
            resourceType = ResourceType.EXTERNAL_API,
            resourceId = "openai.generate",
            tenantId = "#tenantId",
            mode = CircuitBreakerMode.DRY_RUN)
    public String calibrate(String tenantId, String prompt) {
        return llmClient.generate(tenantId, prompt);
    }
}
