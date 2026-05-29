package com.blackblacktiger.circuitbreaker.window;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Serializable sliding-window state used only while the circuit is {@code CLOSED}.
 */
public final class SlidingWindowSnapshot {

    private final SlidingWindowType type;
    private final boolean[] outcomes;
    private final boolean[] slowFlags;
    private final int writeIndex;
    private final int filledCount;
    private final List<CallRecord> timeRecords;

    private SlidingWindowSnapshot(
            SlidingWindowType type,
            boolean[] outcomes,
            boolean[] slowFlags,
            int writeIndex,
            int filledCount,
            List<CallRecord> timeRecords) {
        this.type = Objects.requireNonNull(type);
        this.outcomes = outcomes == null ? new boolean[0] : outcomes.clone();
        this.slowFlags = slowFlags == null ? new boolean[0] : slowFlags.clone();
        this.writeIndex = writeIndex;
        this.filledCount = filledCount;
        this.timeRecords = timeRecords == null
                ? List.of()
                : List.copyOf(timeRecords);
    }

    public static SlidingWindowSnapshot emptyCountBased(int capacity) {
        int size = Math.max(capacity, 1);
        return new SlidingWindowSnapshot(
                SlidingWindowType.COUNT_BASED,
                new boolean[size],
                new boolean[size],
                0,
                0,
                List.of());
    }

    public static SlidingWindowSnapshot emptyTimeBased() {
        return new SlidingWindowSnapshot(
                SlidingWindowType.TIME_BASED,
                new boolean[0],
                new boolean[0],
                0,
                0,
                new ArrayList<>());
    }

    public static SlidingWindowSnapshot fromStorage(
            SlidingWindowType type,
            boolean[] outcomes,
            boolean[] slowFlags,
            int writeIndex,
            int filledCount,
            List<CallRecord> timeRecords) {
        if (type == SlidingWindowType.TIME_BASED) {
            return new SlidingWindowSnapshot(type, new boolean[0], new boolean[0], 0, 0, timeRecords);
        }
        return new SlidingWindowSnapshot(type, outcomes, slowFlags, writeIndex, filledCount, List.of());
    }

    static SlidingWindowMetrics metricsFromCountBasedRing(
            boolean[] outcomes,
            boolean[] slowFlags,
            int writeIndex,
            int filledCount,
            int windowSize) {
        int filled = Math.min(filledCount, windowSize);
        if (filled == 0) {
            return SlidingWindowMetrics.empty();
        }

        long successCalls = 0;
        long failureCalls = 0;
        long slowCalls = 0;
        int startIndex = filled < windowSize ? 0 : writeIndex;
        for (int i = 0; i < filled; i++) {
            int slot = filled < windowSize ? i : (startIndex + i) % windowSize;
            if (outcomes[slot]) {
                successCalls++;
            } else {
                failureCalls++;
            }
            if (slowFlags[slot]) {
                slowCalls++;
            }
        }
        return SlidingWindowMetrics.fromCounts(successCalls, failureCalls, slowCalls);
    }

    static List<CallRecord> retainRecordsAtOrAfter(List<CallRecord> records, Instant cutoff) {
        if (records.isEmpty()) {
            return List.of();
        }
        List<CallRecord> retained = new ArrayList<>();
        for (CallRecord record : records) {
            if (!record.recordedAt().isBefore(cutoff)) {
                retained.add(record);
            }
        }
        return retained;
    }

    static SlidingWindowMetrics metricsFromTimeRecords(List<CallRecord> records, Instant cutoff) {
        long successCalls = 0;
        long failureCalls = 0;
        long slowCalls = 0;
        for (CallRecord record : records) {
            if (record.recordedAt().isBefore(cutoff)) {
                continue;
            }
            if (record.success()) {
                successCalls++;
            } else {
                failureCalls++;
            }
            if (record.slow()) {
                slowCalls++;
            }
        }
        return SlidingWindowMetrics.fromCounts(successCalls, failureCalls, slowCalls);
    }

    static SlidingWindowSnapshot withTimeRecords(List<CallRecord> records) {
        return fromStorage(SlidingWindowType.TIME_BASED, null, null, 0, 0, records);
    }

    public SlidingWindowType type() {
        return type;
    }

    public boolean[] outcomes() {
        return outcomes.clone();
    }

    public boolean[] slowFlags() {
        return slowFlags.clone();
    }

    public int writeIndex() {
        return writeIndex;
    }

    public int filledCount() {
        return filledCount;
    }

    public List<CallRecord> timeRecords() {
        return Collections.unmodifiableList(timeRecords);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof SlidingWindowSnapshot other)) {
            return false;
        }
        return writeIndex == other.writeIndex
                && filledCount == other.filledCount
                && type == other.type
                && Arrays.equals(outcomes, other.outcomes)
                && Arrays.equals(slowFlags, other.slowFlags)
                && Objects.equals(timeRecords, other.timeRecords);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(type, writeIndex, filledCount, timeRecords);
        result = 31 * result + Arrays.hashCode(outcomes);
        result = 31 * result + Arrays.hashCode(slowFlags);
        return result;
    }

    /**
     * One completed call retained by a time-based sliding window.
     */
    public record CallRecord(Instant recordedAt, boolean success, boolean slow) {
        public CallRecord {
            recordedAt = Objects.requireNonNull(recordedAt);
        }
    }
}
