package com.blackblacktiger.circuitbreaker.window;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;

import java.time.Instant;

final class CountBasedSlidingWindowRecorder implements SlidingWindowRecorder {

    static final CountBasedSlidingWindowRecorder INSTANCE = new CountBasedSlidingWindowRecorder();

    private CountBasedSlidingWindowRecorder() {
    }

    @Override
    public SlidingWindowType type() {
        return SlidingWindowType.COUNT_BASED;
    }

    @Override
    public SlidingWindowSnapshot initial(CircuitBreakerConfig config) {
        return SlidingWindowSnapshot.emptyCountBased(config.slidingWindowSizeInCalls());
    }

    @Override
    public SlidingWindowSnapshot record(
            SlidingWindowSnapshot snapshot,
            Instant recordedAt,
            boolean success,
            boolean slow,
            CircuitBreakerConfig config) {
        int windowSize = Math.max(config.slidingWindowSizeInCalls(), 1);
        boolean[] outcomes = snapshot.outcomes();
        boolean[] slowFlags = snapshot.slowFlags();
        if (outcomes.length != windowSize) {
            outcomes = new boolean[windowSize];
            slowFlags = new boolean[windowSize];
        } else {
            outcomes = outcomes.clone();
            slowFlags = slowFlags.clone();
        }

        int index = snapshot.writeIndex();
        int filled = snapshot.filledCount();
        if (filled >= windowSize) {
            filled = windowSize;
        } else {
            filled++;
        }

        outcomes[index] = success;
        slowFlags[index] = slow;
        int nextIndex = (index + 1) % windowSize;
        return SlidingWindowSnapshot.fromStorage(
                SlidingWindowType.COUNT_BASED,
                outcomes,
                slowFlags,
                nextIndex,
                filled,
                null);
    }

    @Override
    public SlidingWindowMetrics metrics(
            SlidingWindowSnapshot snapshot,
            Instant now,
            CircuitBreakerConfig config) {
        int windowSize = Math.max(config.slidingWindowSizeInCalls(), 1);
        return SlidingWindowSnapshot.metricsFromCountBasedRing(
                snapshot.outcomes(),
                snapshot.slowFlags(),
                snapshot.writeIndex(),
                snapshot.filledCount(),
                windowSize);
    }
}
