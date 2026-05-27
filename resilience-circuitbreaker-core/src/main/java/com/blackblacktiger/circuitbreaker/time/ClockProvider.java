package com.blackblacktiger.circuitbreaker.time;

import java.time.Clock;
import java.time.Instant;

/**
 * Provides time for circuit breaker state evaluation.
 */
public interface ClockProvider {

    Instant now();

    static ClockProvider systemUtc() {
        return () -> Instant.now(Clock.systemUTC());
    }

    static ClockProvider fixed(Instant instant) {
        return () -> instant;
    }
}
