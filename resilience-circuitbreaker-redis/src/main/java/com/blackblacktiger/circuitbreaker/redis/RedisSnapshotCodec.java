package com.blackblacktiger.circuitbreaker.redis;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.store.CircuitBreakerStateSnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.time.Instant;
import java.util.LinkedHashMap;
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
            hash.put(FIELD_SLIDING_WINDOW_OUTCOMES, objectMapper.writeValueAsString(snapshot.slidingWindowOutcomes()));
            hash.put(FIELD_SLIDING_WINDOW_SLOW_FLAGS, objectMapper.writeValueAsString(snapshot.slidingWindowSlowFlags()));
            hash.put(FIELD_SLIDING_WINDOW_INDEX, Integer.toString(snapshot.slidingWindowIndex()));
            hash.put(FIELD_SLIDING_WINDOW_FILLED, Integer.toString(snapshot.slidingWindowFilled()));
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
            boolean[] outcomes = objectMapper.readValue(
                    hash.getOrDefault(FIELD_SLIDING_WINDOW_OUTCOMES, EMPTY_JSON_ARRAY), boolean[].class);
            boolean[] slowFlags = objectMapper.readValue(
                    hash.getOrDefault(FIELD_SLIDING_WINDOW_SLOW_FLAGS, EMPTY_JSON_ARRAY), boolean[].class);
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
                    .slidingWindowOutcomes(outcomes)
                    .slidingWindowSlowFlags(slowFlags)
                    .slidingWindowIndex(Integer.parseInt(hash.getOrDefault(FIELD_SLIDING_WINDOW_INDEX, ZERO)))
                    .slidingWindowFilled(Integer.parseInt(hash.getOrDefault(FIELD_SLIDING_WINDOW_FILLED, ZERO)))
                    .build();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to decode snapshot", ex);
        }
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Instant.parse(value);
    }
}
