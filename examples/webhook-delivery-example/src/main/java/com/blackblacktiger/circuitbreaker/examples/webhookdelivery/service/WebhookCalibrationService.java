package com.blackblacktiger.circuitbreaker.examples.webhookdelivery.service;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.examples.webhookdelivery.simulator.WebhookSimulatorService;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.spring.CircuitProtected;
import org.springframework.stereotype.Service;

/**
 * DRY_RUN calibration path: shares circuit state with LIVE delivery for the same resource key,
 * but never blocks calls — use before promoting thresholds to LIVE.
 */
@Service
public class WebhookCalibrationService {

    private final WebhookSimulatorService webhookSimulator;

    public WebhookCalibrationService(WebhookSimulatorService webhookSimulator) {
        this.webhookSimulator = webhookSimulator;
    }

    @CircuitProtected(
            resourceType = ResourceType.EXTERNAL_API,
            tenantId = "#tenantId",
            resourceId = "#endpointId",
            mode = CircuitBreakerMode.DRY_RUN)
    public String calibrate(String tenantId, String endpointId, String payload) {
        return webhookSimulator.simulateDelivery(endpointId, payload);
    }
}
