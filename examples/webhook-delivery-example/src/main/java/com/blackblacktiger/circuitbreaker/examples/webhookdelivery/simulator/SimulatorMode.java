package com.blackblacktiger.circuitbreaker.examples.webhookdelivery.simulator;

import java.util.Locale;

public enum SimulatorMode {

    HEALTHY,
    SLOW,
    FAILING;

    public static SimulatorMode fromParam(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("mode must not be blank");
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "healthy" -> HEALTHY;
            case "slow" -> SLOW;
            case "failing" -> FAILING;
            default -> throw new IllegalArgumentException(
                    "Unknown simulator mode: " + value + " (expected healthy, slow, or failing)");
        };
    }
}
