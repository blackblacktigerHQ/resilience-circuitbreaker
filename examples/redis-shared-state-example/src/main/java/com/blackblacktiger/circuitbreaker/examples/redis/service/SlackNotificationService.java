package com.blackblacktiger.circuitbreaker.examples.redis.service;

import com.blackblacktiger.circuitbreaker.examples.redis.client.SimulatedNotificationClient;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.spring.CircuitProtected;
import org.springframework.stereotype.Service;

@Service
public class SlackNotificationService {

    private final SimulatedNotificationClient notificationClient;

    public SlackNotificationService(SimulatedNotificationClient notificationClient) {
        this.notificationClient = notificationClient;
    }

    @CircuitProtected(
            resourceType = ResourceType.EXTERNAL_API,
            resourceId = "slack.sendMessage",
            fallbackMethod = "slackFallback")
    public String sendMessage(String message) {
        return notificationClient.sendSlackMessage(message);
    }

    public String slackFallback(String message, Throwable cause) {
        return "fallback:slack-unavailable:" + message;
    }
}
