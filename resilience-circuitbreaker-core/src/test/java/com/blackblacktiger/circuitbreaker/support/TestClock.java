package com.blackblacktiger.circuitbreaker.support;

import com.blackblacktiger.circuitbreaker.time.ClockProvider;

import java.time.Duration;
import java.time.Instant;

/**
 * Mutable clock for deterministic time-based tests.
 */
public final class TestClock implements ClockProvider {

    private Instant instant;

    public TestClock(Instant initialInstant) {
        this.instant = initialInstant;
    }

    @Override
    public Instant now() {
        return instant;
    }

    public void advance(Duration duration) {
        instant = instant.plus(duration);
    }
}
