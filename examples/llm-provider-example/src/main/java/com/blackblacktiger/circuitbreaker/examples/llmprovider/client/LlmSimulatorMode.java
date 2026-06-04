package com.blackblacktiger.circuitbreaker.examples.llmprovider.client;

public enum LlmSimulatorMode {
    HEALTHY,
    SLOW,
    FAILING;

    public static LlmSimulatorMode from(String value) {
        return LlmSimulatorMode.valueOf(value.trim().toUpperCase());
    }
}
