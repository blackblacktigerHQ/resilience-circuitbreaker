package com.blackblacktiger.circuitbreaker.example.service;

import com.blackblacktiger.circuitbreaker.core.CircuitBreaker;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.example.client.SimulatedExternalClient;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import org.springframework.stereotype.Service;

@Service
public class TicketService {

    private static final ResourceKey TICKET_KEY = ResourceKey.global(
            ResourceType.SDK_INVOCATION,
            "ticket.create");

    private final CircuitBreakerRegistry registry;
    private final SimulatedExternalClient externalClient;

    public FreshdeskTicketService(CircuitBreakerRegistry registry, SimulatedExternalClient externalClient) {
        this.registry = registry;
        this.externalClient = externalClient;
    }

    public String createTicket(String subject) {
        CircuitBreaker circuitBreaker = registry.get(TICKET_KEY);
        return circuitBreaker.execute(() -> externalClient.createFreshdeskTicket(subject));
    }

    public String currentState() {
        return registry.get(TICKET_KEY).currentState().name();
    }
}
