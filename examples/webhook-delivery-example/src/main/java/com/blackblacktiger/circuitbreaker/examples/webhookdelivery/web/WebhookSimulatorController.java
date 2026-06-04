package com.blackblacktiger.circuitbreaker.examples.webhookdelivery.web;

import com.blackblacktiger.circuitbreaker.examples.webhookdelivery.simulator.SimulatorMode;
import com.blackblacktiger.circuitbreaker.examples.webhookdelivery.simulator.WebhookSimulatorService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/simulator/webhook")
public class WebhookSimulatorController {

    private final WebhookSimulatorService webhookSimulator;

    public WebhookSimulatorController(WebhookSimulatorService webhookSimulator) {
        this.webhookSimulator = webhookSimulator;
    }

    @PostMapping("/{endpointId}/mode")
    public Map<String, Object> setMode(
            @PathVariable String endpointId,
            @RequestParam(name = "mode") String mode) {
        SimulatorMode simulatorMode = SimulatorMode.fromParam(mode);
        webhookSimulator.setMode(endpointId, simulatorMode);
        return Map.of(
                "endpointId", endpointId,
                "mode", simulatorMode.name().toLowerCase());
    }
}
