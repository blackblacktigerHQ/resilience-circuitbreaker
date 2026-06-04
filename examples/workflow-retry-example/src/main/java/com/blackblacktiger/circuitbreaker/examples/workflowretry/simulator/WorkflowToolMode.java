package com.blackblacktiger.circuitbreaker.examples.workflowretry.simulator;

import java.util.Locale;

public enum WorkflowToolMode {

    HEALTHY,
    SLOW,
    FAILING;

    public static WorkflowToolMode fromParam(String value) {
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
