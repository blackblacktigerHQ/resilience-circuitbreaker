package com.blackblacktiger.circuitbreaker.example.service;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.example.client.SimulatedExternalClient;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.spring.CircuitProtected;
import org.springframework.stereotype.Service;

/**
 * DRY_RUN example: calls are never blocked, but calibration events are logged so
 * thresholds can be tuned before switching to LIVE mode on a separate resource.
 */
@Service
public class DryRunEmailService {

    private final SimulatedExternalClient externalClient;

    public DryRunEmailService(SimulatedExternalClient externalClient) {
        this.externalClient = externalClient;
    }

    @CircuitProtected(
            resourceType = ResourceType.EXTERNAL_API,
            resourceId = "email.send",
            mode = CircuitBreakerMode.DRY_RUN)
    public String sendEmail(String message) {
        return externalClient.sendEmail(message);
    }
}
