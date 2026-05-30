package com.blackblacktiger.circuitbreaker.support;

import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEvent;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventPublisher;

public final class ThrowingEventPublisher implements CircuitBreakerEventPublisher {

    @Override
    public void publish(CircuitBreakerEvent event) {
        throw new RuntimeException("publisher failure");
    }
}
