package com.blackblacktiger.circuitbreaker.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Logs circuit breaker events at INFO level with fields useful for DRY_RUN calibration.
 */
public final class LoggingCircuitBreakerEventPublisher implements CircuitBreakerEventPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingCircuitBreakerEventPublisher.class);

    @Override
    public void publish(CircuitBreakerEvent event) {
        if (isCalibrationEvent(event)) {
            LOGGER.info(
                    "circuit-breaker calibration type={} resource={} mode={} timestamp={} "
                            + "oldState={} newState={} reason={} "
                            + "failureCount={} successCount={} slowCallCount={} totalCallCount={} "
                            + "failureRate={} slowCallRate={} durationMs={} exceptionClass={} metadata={}",
                    event.type(),
                    event.resourceKey(),
                    event.mode(),
                    event.timestamp(),
                    event.oldState(),
                    event.newState(),
                    event.reason(),
                    event.failureCount(),
                    event.successCount(),
                    event.slowCallCount(),
                    event.totalCallCount(),
                    event.failureRate(),
                    event.slowCallRate(),
                    formatDuration(event.durationMillis()),
                    formatException(event.exceptionClass()),
                    event.metadata());
            return;
        }

        LOGGER.info(
                "circuit-breaker event type={} resource={} mode={} timestamp={} "
                        + "oldState={} newState={} reason={} "
                        + "failureCount={} successCount={} slowCallCount={} totalCallCount={} "
                        + "failureRate={} slowCallRate={} durationMs={} exceptionClass={}",
                event.type(),
                event.resourceKey(),
                event.mode(),
                event.timestamp(),
                event.oldState(),
                event.newState(),
                event.reason(),
                event.failureCount(),
                event.successCount(),
                event.slowCallCount(),
                event.totalCallCount(),
                event.failureRate(),
                event.slowCallRate(),
                formatDuration(event.durationMillis()),
                formatException(event.exceptionClass()));
    }

    private static boolean isCalibrationEvent(CircuitBreakerEvent event) {
        return switch (event.type()) {
            case STATE_CHANGED, DRY_RUN_WOULD_BLOCK, SLOW_CALL,
                 HALF_OPEN_TRIAL_ALLOWED, HALF_OPEN_TRIAL_REJECTED -> true;
            default -> !event.metadata().isEmpty();
        };
    }

    private static String formatDuration(Long durationMillis) {
        return durationMillis == null ? "-" : Long.toString(durationMillis);
    }

    private static String formatException(String exceptionClass) {
        return exceptionClass == null || exceptionClass.isBlank() ? "-" : exceptionClass;
    }
}
