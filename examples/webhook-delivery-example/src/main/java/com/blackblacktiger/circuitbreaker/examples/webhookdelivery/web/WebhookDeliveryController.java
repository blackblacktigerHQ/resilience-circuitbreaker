package com.blackblacktiger.circuitbreaker.examples.webhookdelivery.web;

import com.blackblacktiger.circuitbreaker.examples.webhookdelivery.config.WebhookResourceKeys;
import com.blackblacktiger.circuitbreaker.examples.webhookdelivery.service.WebhookCalibrationService;
import com.blackblacktiger.circuitbreaker.examples.webhookdelivery.service.WebhookDeliveryRequest;
import com.blackblacktiger.circuitbreaker.examples.webhookdelivery.service.WebhookDeliveryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/webhooks")
public class WebhookDeliveryController {

    private final WebhookDeliveryService deliveryService;
    private final WebhookCalibrationService calibrationService;

    public WebhookDeliveryController(
            WebhookDeliveryService deliveryService,
            WebhookCalibrationService calibrationService) {
        this.deliveryService = deliveryService;
        this.calibrationService = calibrationService;
    }

    @PostMapping("/{tenantId}/{endpointId}/deliver")
    public Map<String, String> deliver(
            @PathVariable String tenantId,
            @PathVariable String endpointId,
            @Valid @RequestBody WebhookDeliveryRequest request) {
        return Map.of(
                "result", deliveryService.deliver(tenantId, endpointId, request.payload()),
                "resourceKey", WebhookResourceKeys.canonicalKey(tenantId, endpointId),
                "mode", "LIVE");
    }

    @PostMapping("/{tenantId}/{endpointId}/deliver/calibrate")
    public Map<String, String> calibrate(
            @PathVariable String tenantId,
            @PathVariable String endpointId,
            @Valid @RequestBody WebhookDeliveryRequest request) {
        return Map.of(
                "result", calibrationService.calibrate(tenantId, endpointId, request.payload()),
                "resourceKey", WebhookResourceKeys.canonicalKey(tenantId, endpointId),
                "mode", "DRY_RUN");
    }
}
