package com.blackblacktiger.circuitbreaker.window;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

final class TimeBasedSlidingWindowRecorder implements SlidingWindowRecorder {

    static final TimeBasedSlidingWindowRecorder INSTANCE = new TimeBasedSlidingWindowRecorder();

    private TimeBasedSlidingWindowRecorder() {
    }

    @Override
    public SlidingWindowType type() {
        return SlidingWindowType.TIME_BASED;
    }

    @Override
    public SlidingWindowSnapshot initial(CircuitBreakerConfig config) {
        return SlidingWindowSnapshot.emptyTimeBased();
    }

    @Override
    public SlidingWindowSnapshot record(
            SlidingWindowSnapshot snapshot,
            Instant recordedAt,
            boolean success,
            boolean slow,
            CircuitBreakerConfig config) {
        Instant cutoff = config.slidingWindowCutoffAt(recordedAt);
        List<SlidingWindowSnapshot.CallRecord> retained =
                new ArrayList<>(SlidingWindowSnapshot.retainRecordsAtOrAfter(snapshot.timeRecords(), cutoff));
        retained.add(new SlidingWindowSnapshot.CallRecord(recordedAt, success, slow));
        return SlidingWindowSnapshot.withTimeRecords(retained);
    }

    @Override
    public SlidingWindowMetrics metrics(
            SlidingWindowSnapshot snapshot,
            Instant now,
            CircuitBreakerConfig config) {
        return SlidingWindowSnapshot.metricsFromTimeRecords(
                snapshot.timeRecords(),
                config.slidingWindowCutoffAt(now));
    }

    SlidingWindowSnapshot evictExpired(
            SlidingWindowSnapshot snapshot,
            Instant now,
            CircuitBreakerConfig config) {
        Instant cutoff = config.slidingWindowCutoffAt(now);
        List<SlidingWindowSnapshot.CallRecord> retained =
                SlidingWindowSnapshot.retainRecordsAtOrAfter(snapshot.timeRecords(), cutoff);
        if (retained.size() == snapshot.timeRecords().size()) {
            return snapshot;
        }
        return SlidingWindowSnapshot.withTimeRecords(retained);
    }
}
