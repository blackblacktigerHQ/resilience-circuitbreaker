package com.blackblacktiger.circuitbreaker.example.client;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class SimulatedExternalClient {

    private final AtomicBoolean simulateFailures = new AtomicBoolean(false);

    public void setSimulateFailures(boolean enabled) {
        simulateFailures.set(enabled);
    }

    public boolean isSimulatingFailures() {
        return simulateFailures.get();
    }

    public String sendSlackMessage(String message) {
        maybeFail("slack.sendMessage");
        return "slack-ok:" + message;
    }

    public String executeTemplate(String tenantId, String templateId) {
        maybeFail("template:" + templateId);
        return "template-ok:" + tenantId + "/" + templateId;
    }

    public String createFreshdeskTicket(String subject) {
        maybeFail("freshdesk.createTicket");
        return "ticket-ok:" + subject;
    }

    public String sendEmail(String message) {
        maybeFail("email.send");
        return "email-ok:" + message;
    }

    private void maybeFail(String operation) {
        if (simulateFailures.get()) {
            throw new RuntimeException("Simulated failure for " + operation);
        }
    }
}
