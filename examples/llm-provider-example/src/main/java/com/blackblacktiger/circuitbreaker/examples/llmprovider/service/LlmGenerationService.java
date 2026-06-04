package com.blackblacktiger.circuitbreaker.examples.llmprovider.service;

import com.blackblacktiger.circuitbreaker.examples.llmprovider.client.SimulatedLlmClient;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.spring.CircuitProtected;
import org.springframework.stereotype.Service;

@Service
public class LlmGenerationService {

    private final SimulatedLlmClient llmClient;

    public LlmGenerationService(SimulatedLlmClient llmClient) {
        this.llmClient = llmClient;
    }

    @CircuitProtected(
            resourceType = ResourceType.EXTERNAL_API,
            resourceId = "openai.generate",
            tenantId = "#tenantId",
            fallbackMethod = "generateFallback")
    public String generate(String tenantId, String prompt) {
        return llmClient.generate(tenantId, prompt);
    }

    public String generateFallback(String tenantId, String prompt, Throwable cause) {
        return "fallback:degraded-llm:tenant=" + tenantId + ":prompt=" + abbreviate(prompt);
    }

    private static String abbreviate(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return "empty";
        }
        return prompt.length() <= 24 ? prompt : prompt.substring(0, 24) + "...";
    }
}
