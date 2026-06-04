package com.blackblacktiger.circuitbreaker.example.web;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.example.client.SimulatedExternalClient;
import com.blackblacktiger.circuitbreaker.example.service.DryRunEmailService;
import com.blackblacktiger.circuitbreaker.example.service.SlackNotificationService;
import com.blackblacktiger.circuitbreaker.example.service.TicketService;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class DemoController {

    private final SimulatedExternalClient externalClient;
    private final SlackNotificationService slackService;
    private final DryRunEmailService dryRunEmailService;
    private final TicketService ticketService;
    private final CircuitBreakerRegistry registry;

    public DemoController(
            SimulatedExternalClient externalClient,
            SlackNotificationService slackService,
            DryRunEmailService dryRunEmailService,
            TicketService ticketService,
            CircuitBreakerRegistry registry) {
        this.externalClient = externalClient;
        this.slackService = slackService;
        this.dryRunEmailService = dryRunEmailService;
        this.ticketService = ticketService;
        this.registry = registry;
    }

    @PostMapping("/demo/simulate-failures")
    public Map<String, Object> simulateFailures(@RequestParam(name = "enabled", defaultValue = "true") boolean enabled) {
        externalClient.setSimulateFailures(enabled);
        return Map.of(
                "simulateFailures", externalClient.isSimulatingFailures(),
                "hint", "POST /api/slack/messages (LIVE) or /api/email/messages (DRY_RUN)");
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
                "resourceKey", "GLOBAL:EXTERNAL_API:email.send");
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
        ResourceKey resourceKey = ResourceKey.parse(tenantId + ":" + resourceType + ":" + resourceId);
        CircuitBreakerState state = registry.get(resourceKey).currentState();
        return Map.of(
                "resourceKey", resourceKey.toCanonicalString(),
                "state", state.name());
    }

    @GetMapping("/tickets/state")
    public Map<String, String> ticketState() {
        return Map.of("state", ticketService.currentState());
    }

    public record MessageRequest(@NotBlank String message) {
    }

    public record TicketRequest(@NotBlank String subject) {
    }
}
