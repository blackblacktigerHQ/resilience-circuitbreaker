package com.blackblacktiger.circuitbreaker.event;

/**
 * Publishes circuit breaker events to external observers.
 */
public interface CircuitBreakerEventPublisher {

    void publish(CircuitBreakerEvent event);
}
