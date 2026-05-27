package com.blackblacktiger.circuitbreaker.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Logs circuit breaker events at INFO level.
 */
public final class LoggingCircuitBreakerEventPublisher implements CircuitBreakerEventPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingCircuitBreakerEventPublisher.class);

    @Override
    public void publish(CircuitBreakerEvent event) {
        LOGGER.info(
                "circuit-breaker event type={} resource={} mode={} oldState={} newState={} reason={} failureRate={} slowCallRate={}",
                event.type(),
                event.resourceKey(),
                event.mode(),
                event.oldState(),
                event.newState(),
                event.reason(),
                event.failureRate(),
                event.slowCallRate());
    }
}
