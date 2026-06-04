package com.blackblacktiger.circuitbreaker.examples.webhookdelivery.simulator;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class WebhookSimulatorService {

    static final long SLOW_DELIVERY_DELAY_MILLIS = 2_500L;

    private final Map<String, SimulatorMode> endpointModes = new ConcurrentHashMap<>();

    public void setMode(String endpointId, SimulatorMode mode) {
        endpointModes.put(endpointId, mode);
    }

    public SimulatorMode getMode(String endpointId) {
        return endpointModes.getOrDefault(endpointId, SimulatorMode.HEALTHY);
    }

    public String simulateDelivery(String endpointId, String payload) {
        SimulatorMode mode = getMode(endpointId);
        return switch (mode) {
            case HEALTHY -> delivered(endpointId, payload);
            case SLOW -> deliverSlow(endpointId, payload);
            case FAILING -> throw new RuntimeException("Simulated webhook delivery failure for endpoint " + endpointId);
        };
    }

    private String deliverSlow(String endpointId, String payload) {
        try {
            Thread.sleep(SLOW_DELIVERY_DELAY_MILLIS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted during slow webhook simulation", ex);
        }
        return delivered(endpointId, payload);
    }

    private static String delivered(String endpointId, String payload) {
        return "webhook-delivered:" + endpointId + ":" + payload;
    }
}
