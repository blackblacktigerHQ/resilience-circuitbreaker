package com.blackblacktiger.circuitbreaker.window;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;

import java.time.Instant;

/**
 * Selects the configured sliding-window recorder and applies CLOSED-state window maintenance.
 */
public final class SlidingWindowSupport {

    private SlidingWindowSupport() {
    }

    public static SlidingWindowRecorder recorder(CircuitBreakerConfig config) {
        return switch (config.slidingWindowType()) {
            case TIME_BASED -> TimeBasedSlidingWindowRecorder.INSTANCE;
            case COUNT_BASED -> CountBasedSlidingWindowRecorder.INSTANCE;
        };
    }

    public static SlidingWindowSnapshot initialWindow(CircuitBreakerConfig config) {
        return recorder(config).initial(config);
    }

    public static SlidingWindowSnapshot recordClosedCall(
            SlidingWindowSnapshot snapshot,
            Instant recordedAt,
            boolean success,
            boolean slow,
            CircuitBreakerConfig config) {
        SlidingWindowRecorder recorder = recorder(config);
        SlidingWindowSnapshot current = snapshot == null ? recorder.initial(config) : snapshot;
        return recorder.record(current, recordedAt, success, slow, config);
    }

    public static SlidingWindowMetrics metrics(
            SlidingWindowSnapshot snapshot,
            Instant now,
            CircuitBreakerConfig config) {
        if (snapshot == null) {
            return SlidingWindowMetrics.empty();
        }
        return recorder(config).metrics(snapshot, now, config);
    }

    public static SlidingWindowSnapshot refreshTimeBasedWindow(
            SlidingWindowSnapshot snapshot,
            Instant now,
            CircuitBreakerConfig config) {
        if (config.slidingWindowType() != SlidingWindowType.TIME_BASED || snapshot == null) {
            return snapshot;
        }
        return TimeBasedSlidingWindowRecorder.INSTANCE.evictExpired(snapshot, now, config);
    }

    public static SlidingWindowSnapshot reset(CircuitBreakerConfig config) {
        return initialWindow(config);
    }
}
