package com.blackblacktiger.circuitbreaker.examples.redis.web;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.examples.redis.client.SimulatedNotificationClient;
import com.blackblacktiger.circuitbreaker.examples.redis.service.SlackNotificationService;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class RedisDemoController {

    private static final ResourceKey SLACK_KEY =
            ResourceKey.global(ResourceType.EXTERNAL_API, "slack.sendMessage");

    private final SimulatedNotificationClient notificationClient;
    private final SlackNotificationService slackService;
    private final CircuitBreakerRegistry registry;
    private final String instanceId;

    public RedisDemoController(
            SimulatedNotificationClient notificationClient,
            SlackNotificationService slackService,
            CircuitBreakerRegistry registry,
            @Value("${demo.instance-id:instance-1}") String instanceId) {
        this.notificationClient = notificationClient;
        this.slackService = slackService;
        this.registry = registry;
        this.instanceId = instanceId;
    }

    @GetMapping("/instance")
    public Map<String, String> instance() {
        return Map.of("instanceId", instanceId);
    }

    @PostMapping("/demo/simulate-failures")
    public Map<String, Object> simulateFailures(@RequestParam(name = "enabled", defaultValue = "true") boolean enabled) {
        notificationClient.setSimulateFailures(enabled);
        return Map.of(
                "instanceId", instanceId,
                "simulateFailures", notificationClient.isSimulatingFailures());
    }

    @PostMapping("/slack/messages")
    public Map<String, String> sendSlack(@Valid @RequestBody MessageRequest request) {
        return Map.of(
                "instanceId", instanceId,
                "result", slackService.sendMessage(request.message()));
    }

    @GetMapping("/slack/state")
    public Map<String, String> slackState() {
        CircuitBreakerState state = registry.get(SLACK_KEY).currentState();
        return Map.of(
                "instanceId", instanceId,
                "resourceKey", SLACK_KEY.toCanonicalString(),
                "state", state.name());
    }

    public record MessageRequest(@NotBlank String message) {
    }
}
