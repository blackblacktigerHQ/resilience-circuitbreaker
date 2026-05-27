package com.blackblacktiger.circuitbreaker.example.web;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.example.client.SimulatedExternalClient;
import com.blackblacktiger.circuitbreaker.example.service.FreshdeskTicketService;
import com.blackblacktiger.circuitbreaker.example.service.SlackNotificationService;
import com.blackblacktiger.circuitbreaker.example.service.TemplateExecutionService;
import com.blackblacktiger.circuitbreaker.example.service.TemplateRequest;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class DemoController {

    private final SimulatedExternalClient externalClient;
    private final SlackNotificationService slackService;
    private final TemplateExecutionService templateService;
    private final FreshdeskTicketService freshdeskService;
    private final CircuitBreakerRegistry registry;

    public DemoController(
            SimulatedExternalClient externalClient,
            SlackNotificationService slackService,
            TemplateExecutionService templateService,
            FreshdeskTicketService freshdeskService,
            CircuitBreakerRegistry registry) {
        this.externalClient = externalClient;
        this.slackService = slackService;
        this.templateService = templateService;
        this.freshdeskService = freshdeskService;
        this.registry = registry;
    }

    @PostMapping("/demo/simulate-failures")
    public Map<String, Object> simulateFailures(@RequestParam(defaultValue = "true") boolean enabled) {
        externalClient.setSimulateFailures(enabled);
        return Map.of(
                "simulateFailures", externalClient.isSimulatingFailures(),
                "hint", "Call protected endpoints repeatedly while enabled to open the circuit");
    }

    @PostMapping("/slack/messages")
    public Map<String, String> sendSlack(@RequestBody MessageRequest request) {
        return Map.of("result", slackService.sendMessage(request.message()));
    }

    @PostMapping("/templates/execute")
    public Map<String, String> executeTemplate(@RequestBody TemplateRequest request) {
        return Map.of("result", templateService.execute(request));
    }

    @PostMapping("/freshdesk/tickets")
    public Map<String, String> createTicket(@RequestBody TicketRequest request) {
        return Map.of("result", freshdeskService.createTicket(request.subject()));
    }

    @GetMapping("/circuit-breakers/{tenantId}/{resourceType}/{resourceId}/state")
    public Map<String, String> circuitState(
            @PathVariable String tenantId,
            @PathVariable String resourceType,
            @PathVariable String resourceId) {
        ResourceKey resourceKey = buildResourceKey(tenantId, resourceType, resourceId);
        CircuitBreakerState state = registry.get(resourceKey).currentState();
        return Map.of(
                "resourceKey", resourceKey.toCanonicalString(),
                "state", state.name());
    }

    @GetMapping("/freshdesk/state")
    public Map<String, String> freshdeskState() {
        return Map.of("state", freshdeskService.currentState());
    }

    private static ResourceKey buildResourceKey(String tenantId, String resourceType, String resourceId) {
        try {
            ResourceType type = ResourceType.valueOf(resourceType);
            if ("GLOBAL".equalsIgnoreCase(tenantId)) {
                return ResourceKey.global(type, resourceId);
            }
            return ResourceKey.of(tenantId, type, resourceId);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid resource type: " + resourceType);
        }
    }

    public record MessageRequest(String message) {
    }

    public record TicketRequest(String subject) {
    }
}
