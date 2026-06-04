package com.blackblacktiger.circuitbreaker.examples.redis.client;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class SimulatedNotificationClient {

    private final AtomicBoolean simulateFailures = new AtomicBoolean(false);

    public void setSimulateFailures(boolean enabled) {
        simulateFailures.set(enabled);
    }

    public boolean isSimulatingFailures() {
        return simulateFailures.get();
    }

    public String sendSlackMessage(String message) {
        maybeFail();
        return "slack-ok:" + message;
    }

    private void maybeFail() {
        if (simulateFailures.get()) {
            throw new RuntimeException("Simulated Slack failure");
        }
    }
}
