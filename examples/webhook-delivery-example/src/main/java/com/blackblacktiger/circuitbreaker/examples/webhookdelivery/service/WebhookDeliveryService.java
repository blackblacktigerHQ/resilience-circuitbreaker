package com.blackblacktiger.circuitbreaker.examples.webhookdelivery.service;

import com.blackblacktiger.circuitbreaker.examples.webhookdelivery.simulator.WebhookSimulatorService;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.spring.CircuitProtected;
import org.springframework.stereotype.Service;

@Service
public class WebhookDeliveryService {

    private final WebhookSimulatorService webhookSimulator;

    public WebhookDeliveryService(WebhookSimulatorService webhookSimulator) {
        this.webhookSimulator = webhookSimulator;
    }

    @CircuitProtected(
            resourceType = ResourceType.EXTERNAL_API,
            tenantId = "#tenantId",
            resourceId = "#endpointId",
            fallbackMethod = "deliveryFallback")
    public String deliver(String tenantId, String endpointId, String payload) {
        return webhookSimulator.simulateDelivery(endpointId, payload);
    }

    public String deliveryFallback(String tenantId, String endpointId, String payload, Throwable cause) {
        return "queued-for-retry:" + tenantId + "/" + endpointId + ":" + payload;
    }
}
