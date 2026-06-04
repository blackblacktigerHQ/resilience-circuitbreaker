package com.blackblacktiger.circuitbreaker.examples.llmprovider.client;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicReference;

@Component
public class SimulatedLlmClient {

    private static final long SLOW_LATENCY_MILLIS = 2500L;

    private final AtomicReference<LlmSimulatorMode> mode = new AtomicReference<>(LlmSimulatorMode.HEALTHY);

    public void setMode(LlmSimulatorMode mode) {
        this.mode.set(mode);
    }

    public LlmSimulatorMode mode() {
        return mode.get();
    }

    public String generate(String tenantId, String prompt) {
        return switch (mode.get()) {
            case HEALTHY -> "llm-ok:" + tenantId + ":" + abbreviate(prompt);
            case SLOW -> respondAfterDelay(tenantId, prompt);
            case FAILING -> throw new RuntimeException("Simulated OpenAI failure for tenant " + tenantId);
        };
    }

    private String respondAfterDelay(String tenantId, String prompt) {
        sleep(SLOW_LATENCY_MILLIS);
        return "llm-slow-ok:" + tenantId + ":" + abbreviate(prompt);
    }

    private static String abbreviate(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return "empty";
        }
        return prompt.length() <= 32 ? prompt : prompt.substring(0, 32) + "...";
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while simulating slow LLM call", ex);
        }
    }
}
