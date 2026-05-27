package com.blackblacktiger.circuitbreaker.example.service;

import com.blackblacktiger.circuitbreaker.example.client.SimulatedExternalClient;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.spring.CircuitProtected;
import org.springframework.stereotype.Service;

@Service
public class SlackNotificationService {

    private final SimulatedExternalClient externalClient;

    public SlackNotificationService(SimulatedExternalClient externalClient) {
        this.externalClient = externalClient;
    }

    @CircuitProtected(
            resourceType = ResourceType.EXTERNAL_API,
            resourceId = "slack.sendMessage",
            fallbackMethod = "slackFallback")
    public String sendMessage(String message) {
        return externalClient.sendSlackMessage(message);
    }

    public String slackFallback(String message, Throwable cause) {
        return "fallback:slack-unavailable:" + message;
    }
}
