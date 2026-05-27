package com.blackblacktiger.circuitbreaker.example.service;

import com.blackblacktiger.circuitbreaker.example.client.SimulatedExternalClient;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.spring.CircuitProtected;
import org.springframework.stereotype.Service;

@Service
public class TemplateExecutionService {

    private final SimulatedExternalClient externalClient;

    public TemplateExecutionService(SimulatedExternalClient externalClient) {
        this.externalClient = externalClient;
    }

    @CircuitProtected(
            resourceType = ResourceType.EXTERNAL_API,
            resourceId = "#request.templateId",
            tenantId = "#request.tenantId")
    public String execute(TemplateRequest request) {
        return externalClient.executeTemplate(request.tenantId(), request.templateId());
    }
}
