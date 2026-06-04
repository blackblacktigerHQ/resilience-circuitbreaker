package com.blackblacktiger.circuitbreaker.examples.webhookdelivery.web;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/circuit-breakers")
public class CircuitBreakerStatusController {

    private final CircuitBreakerRegistry registry;
    private final CircuitBreakerConfigRepository configRepository;

    public CircuitBreakerStatusController(
            CircuitBreakerRegistry registry,
            CircuitBreakerConfigRepository configRepository) {
        this.registry = registry;
        this.configRepository = configRepository;
    }

    @GetMapping("/{tenantId}/{resourceType}/{resourceId}")
    public Map<String, Object> status(
            @PathVariable String tenantId,
            @PathVariable String resourceType,
            @PathVariable String resourceId) {
        ResourceType type = ResourceType.valueOf(resourceType);
        ResourceKey resourceKey = ResourceKey.of(tenantId, type, resourceId);
        CircuitBreakerState state = registry.get(resourceKey).currentState();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("tenantId", tenantId);
        response.put("resourceType", resourceType);
        response.put("resourceId", resourceId);
        response.put("canonicalKey", resourceKey.toCanonicalString());
        response.put("state", state.name());
        response.put("mode", configRepository.getConfig(resourceKey).mode().name());
        return response;
    }
}
