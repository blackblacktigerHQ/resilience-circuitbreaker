package com.blackblacktiger.circuitbreaker.redis;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.store.CircuitBreakerStateSnapshot;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowSnapshot;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class RedisSnapshotCodec {

    private static final String FIELD_RESOURCE_KEY = "resourceKey";
    private static final String FIELD_STATE = "state";
    private static final String FIELD_FAILURE_COUNT = "failureCount";
    private static final String FIELD_SUCCESS_COUNT = "successCount";
    private static final String FIELD_SLOW_CALL_COUNT = "slowCallCount";
    private static final String FIELD_TOTAL_CALL_COUNT = "totalCallCount";
    private static final String FIELD_HALF_OPEN_ATTEMPT_COUNT = "halfOpenAttemptCount";
    private static final String FIELD_HALF_OPEN_SUCCESS_COUNT = "halfOpenSuccessCount";
    private static final String FIELD_STATE_CHANGED_AT = "stateChangedAt";
    private static final String FIELD_OPEN_UNTIL = "openUntil";
    private static final String FIELD_LAST_TRANSITION_REASON = "lastTransitionReason";
    private static final String FIELD_SLIDING_WINDOW = "slidingWindow";
    private static final String FIELD_SLIDING_WINDOW_OUTCOMES = "slidingWindowOutcomes";
    private static final String FIELD_SLIDING_WINDOW_SLOW_FLAGS = "slidingWindowSlowFlags";
    private static final String FIELD_SLIDING_WINDOW_INDEX = "slidingWindowIndex";
    private static final String FIELD_SLIDING_WINDOW_FILLED = "slidingWindowFilled";
    private static final String EMPTY_JSON_ARRAY = "[]";
    private static final String ZERO = "0";

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    Map<String, String> toHash(CircuitBreakerStateSnapshot snapshot) {
        try {
            Map<String, String> hash = new LinkedHashMap<>();
            hash.put(FIELD_RESOURCE_KEY, snapshot.resourceKey().toCanonicalString());
            hash.put(FIELD_STATE, snapshot.state().name());
            hash.put(FIELD_FAILURE_COUNT, Long.toString(snapshot.failureCount()));
            hash.put(FIELD_SUCCESS_COUNT, Long.toString(snapshot.successCount()));
            hash.put(FIELD_SLOW_CALL_COUNT, Long.toString(snapshot.slowCallCount()));
            hash.put(FIELD_TOTAL_CALL_COUNT, Long.toString(snapshot.totalCallCount()));
            hash.put(FIELD_HALF_OPEN_ATTEMPT_COUNT, Long.toString(snapshot.halfOpenAttemptCount()));
            hash.put(FIELD_HALF_OPEN_SUCCESS_COUNT, Long.toString(snapshot.halfOpenSuccessCount()));
            hash.put(FIELD_STATE_CHANGED_AT, snapshot.stateChangedAt() == null ? "" : snapshot.stateChangedAt().toString());
            hash.put(FIELD_OPEN_UNTIL, snapshot.openUntil() == null ? "" : snapshot.openUntil().toString());
            hash.put(FIELD_LAST_TRANSITION_REASON,
                    snapshot.lastTransitionReason() == null ? "" : snapshot.lastTransitionReason());
            if (snapshot.slidingWindow() != null) {
                hash.put(FIELD_SLIDING_WINDOW, objectMapper.writeValueAsString(toStorage(snapshot.slidingWindow())));
            }
            return hash;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to encode snapshot", ex);
        }
    }

    CircuitBreakerStateSnapshot fromHash(Map<String, String> hash) {
        if (hash == null || hash.isEmpty()) {
            return null;
        }
        try {
            ResourceKey resourceKey = ResourceKey.parse(hash.get(FIELD_RESOURCE_KEY));
            SlidingWindowSnapshot slidingWindow = decodeSlidingWindow(hash);
            return CircuitBreakerStateSnapshot.builder(resourceKey)
                    .state(CircuitBreakerState.valueOf(hash.get(FIELD_STATE)))
                    .failureCount(Long.parseLong(hash.getOrDefault(FIELD_FAILURE_COUNT, ZERO)))
                    .successCount(Long.parseLong(hash.getOrDefault(FIELD_SUCCESS_COUNT, ZERO)))
                    .slowCallCount(Long.parseLong(hash.getOrDefault(FIELD_SLOW_CALL_COUNT, ZERO)))
                    .totalCallCount(Long.parseLong(hash.getOrDefault(FIELD_TOTAL_CALL_COUNT, ZERO)))
                    .halfOpenAttemptCount(Long.parseLong(hash.getOrDefault(FIELD_HALF_OPEN_ATTEMPT_COUNT, ZERO)))
                    .halfOpenSuccessCount(Long.parseLong(hash.getOrDefault(FIELD_HALF_OPEN_SUCCESS_COUNT, ZERO)))
                    .stateChangedAt(parseInstant(hash.get(FIELD_STATE_CHANGED_AT)))
                    .openUntil(parseInstant(hash.get(FIELD_OPEN_UNTIL)))
                    .lastTransitionReason(hash.getOrDefault(FIELD_LAST_TRANSITION_REASON, ""))
                    .slidingWindow(slidingWindow)
                    .build();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to decode snapshot", ex);
        }
    }

    private SlidingWindowSnapshot decodeSlidingWindow(Map<String, String> hash) throws Exception {
        String encoded = hash.get(FIELD_SLIDING_WINDOW);
        if (encoded != null && !encoded.isBlank()) {
            SlidingWindowStorage storage = objectMapper.readValue(encoded, SlidingWindowStorage.class);
            return fromStorage(storage);
        }
        if (!hash.containsKey(FIELD_SLIDING_WINDOW_OUTCOMES)) {
            return null;
        }
        boolean[] outcomes = objectMapper.readValue(
                hash.getOrDefault(FIELD_SLIDING_WINDOW_OUTCOMES, EMPTY_JSON_ARRAY), boolean[].class);
        boolean[] slowFlags = objectMapper.readValue(
                hash.getOrDefault(FIELD_SLIDING_WINDOW_SLOW_FLAGS, EMPTY_JSON_ARRAY), boolean[].class);
        return SlidingWindowSnapshot.fromStorage(
                SlidingWindowType.COUNT_BASED,
                outcomes,
                slowFlags,
                Integer.parseInt(hash.getOrDefault(FIELD_SLIDING_WINDOW_INDEX, ZERO)),
                Integer.parseInt(hash.getOrDefault(FIELD_SLIDING_WINDOW_FILLED, ZERO)),
                List.of());
    }

    private static SlidingWindowStorage toStorage(SlidingWindowSnapshot snapshot) {
        SlidingWindowStorage storage = new SlidingWindowStorage();
        storage.type = snapshot.type().name();
        storage.outcomes = snapshot.outcomes();
        storage.slowFlags = snapshot.slowFlags();
        storage.writeIndex = snapshot.writeIndex();
        storage.filledCount = snapshot.filledCount();
        storage.records = new ArrayList<>();
        for (SlidingWindowSnapshot.CallRecord record : snapshot.timeRecords()) {
            CallRecordStorage callRecord = new CallRecordStorage();
            callRecord.recordedAt = record.recordedAt().toString();
            callRecord.success = record.success();
            callRecord.slow = record.slow();
            storage.records.add(callRecord);
        }
        return storage;
    }

    private static SlidingWindowSnapshot fromStorage(SlidingWindowStorage storage) {
        SlidingWindowType type = SlidingWindowType.valueOf(storage.type);
        if (type == SlidingWindowType.TIME_BASED) {
            List<SlidingWindowSnapshot.CallRecord> records = new ArrayList<>();
            if (storage.records != null) {
                for (CallRecordStorage record : storage.records) {
                    records.add(new SlidingWindowSnapshot.CallRecord(
                            Instant.parse(record.recordedAt),
                            record.success,
                            record.slow));
                }
            }
            return SlidingWindowSnapshot.fromStorage(type, null, null, 0, 0, records);
        }
        return SlidingWindowSnapshot.fromStorage(
                type,
                storage.outcomes == null ? new boolean[0] : storage.outcomes,
                storage.slowFlags == null ? new boolean[0] : storage.slowFlags,
                storage.writeIndex,
                storage.filledCount,
                List.of());
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Instant.parse(value);
    }

    static final class SlidingWindowStorage {
        public String type;
        public boolean[] outcomes;
        public boolean[] slowFlags;
        public int writeIndex;
        public int filledCount;
        public List<CallRecordStorage> records;
    }

    static final class CallRecordStorage {
        public String recordedAt;
        public boolean success;
        public boolean slow;
    }
}
