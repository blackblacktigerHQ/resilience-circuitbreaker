package com.blackblacktiger.circuitbreaker.examples.workflowretry.service;

public record WorkflowExecutionRequest(String payload) {

    public WorkflowExecutionRequest {
        if (payload == null) {
            payload = "";
        }
    }
}
