package com.blackblacktiger.circuitbreaker.window;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;

import java.time.Instant;

/**
 * Records completed calls and derives window metrics while the circuit is {@code CLOSED}.
 */
public interface SlidingWindowRecorder {

    SlidingWindowType type();

    SlidingWindowSnapshot initial(CircuitBreakerConfig config);

    SlidingWindowSnapshot record(
            SlidingWindowSnapshot snapshot,
            Instant recordedAt,
            boolean success,
            boolean slow,
            CircuitBreakerConfig config);

    SlidingWindowMetrics metrics(
            SlidingWindowSnapshot snapshot,
            Instant now,
            CircuitBreakerConfig config);
}
