package com.blackblacktiger.circuitbreaker.event;

/**
 * Event publisher that discards all events.
 */
public final class NoOpCircuitBreakerEventPublisher implements CircuitBreakerEventPublisher {

    public static final NoOpCircuitBreakerEventPublisher INSTANCE = new NoOpCircuitBreakerEventPublisher();

    private NoOpCircuitBreakerEventPublisher() {
    }

    @Override
    public void publish(CircuitBreakerEvent event) {
        // no-op
    }
}
