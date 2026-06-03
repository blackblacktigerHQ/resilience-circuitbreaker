package com.blackblacktiger.circuitbreaker.example.web;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.example.client.SimulatedExternalClient;
import com.blackblacktiger.circuitbreaker.example.service.DryRunEmailService;
import com.blackblacktiger.circuitbreaker.example.service.SlackNotificationService;
import com.blackblacktiger.circuitbreaker.example.service.TemplateExecutionService;
import com.blackblacktiger.circuitbreaker.example.service.TemplateRequest;
import com.blackblacktiger.circuitbreaker.example.service.TicketService;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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
    private final DryRunEmailService dryRunEmailService;
    private final TemplateExecutionService templateService;
    private final TicketService ticketService;
    private final CircuitBreakerRegistry registry;

    public DemoController(
            SimulatedExternalClient externalClient,
            SlackNotificationService slackService,
            DryRunEmailService dryRunEmailService,
            TemplateExecutionService templateService,
            TicketService ticketService,
            CircuitBreakerRegistry registry) {
        this.externalClient = externalClient;
        this.slackService = slackService;
        this.dryRunEmailService = dryRunEmailService;
        this.templateService = templateService;
        this.ticketService = ticketService;
        this.registry = registry;
    }

    @PostMapping("/demo/simulate-failures")
    public Map<String, Object> simulateFailures(@RequestParam(name = "enabled", defaultValue = "true") boolean enabled) {
        externalClient.setSimulateFailures(enabled);
        return Map.of(
                "simulateFailures", externalClient.isSimulatingFailures(),
                "hint", "Use /api/email/messages (DRY_RUN) or /api/slack/messages (LIVE) while failures are enabled");
    }

    @PostMapping("/slack/messages")
    public Map<String, String> sendSlack(@Valid @RequestBody MessageRequest request) {
        return Map.of("result", slackService.sendMessage(request.message()));
    }

    @PostMapping("/email/messages")
    public Map<String, Object> sendEmail(@Valid @RequestBody MessageRequest request) {
        return Map.of(
                "result", dryRunEmailService.sendEmail(request.message()),
                "mode", "DRY_RUN",
                "resourceKey", "GLOBAL:EXTERNAL_API:email.send",
                "hint", "Check logs for circuit-breaker calibration events; calls are never blocked in DRY_RUN");
    }

    @PostMapping("/templates/execute")
    public Map<String, String> executeTemplate(@Valid @RequestBody TemplateRequest request) {
        return Map.of("result", templateService.execute(request));
    }

    @PostMapping("/tickets")
    public Map<String, String> createTicket(@Valid @RequestBody TicketRequest request) {
        return Map.of("result", ticketService.createTicket(request.subject()));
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

    @GetMapping("/tickets/state")
    public Map<String, String> ticketState() {
        return Map.of("state", ticketService.currentState());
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

    public record MessageRequest(@NotBlank String message) {
    }

    public record TicketRequest(@NotBlank String subject) {
    }
}
