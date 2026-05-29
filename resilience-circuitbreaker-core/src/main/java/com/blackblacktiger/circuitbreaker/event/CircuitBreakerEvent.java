package com.blackblacktiger.circuitbreaker.event;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable circuit breaker event emitted to {@link CircuitBreakerEventPublisher} implementations.
 *
 * <p>Call-related events include snapshot counters and rates at emit time. {@link #metadata()} may
 * contain calibration keys (prefixed {@code config.} or {@code snapshot.}) on state transitions and
 * DRY_RUN events — see the README DRY_RUN section for the full key set.
 */
public final class CircuitBreakerEvent {

    private final UUID eventId;
    private final CircuitBreakerEventType type;
    private final ResourceKey resourceKey;
    private final CircuitBreakerState oldState;
    private final CircuitBreakerState newState;
    private final CircuitBreakerMode mode;
    private final String reason;
    private final Instant timestamp;
    private final long failureCount;
    private final long successCount;
    private final long slowCallCount;
    private final long totalCallCount;
    private final double failureRate;
    private final double slowCallRate;
    private final Long durationMillis;
    private final String exceptionClass;
    private final Map<String, String> metadata;

    private CircuitBreakerEvent(Builder builder) {
        this.eventId = builder.eventId;
        this.type = builder.type;
        this.resourceKey = builder.resourceKey;
        this.oldState = builder.oldState;
        this.newState = builder.newState;
        this.mode = builder.mode;
        this.reason = builder.reason;
        this.timestamp = builder.timestamp;
        this.failureCount = builder.failureCount;
        this.successCount = builder.successCount;
        this.slowCallCount = builder.slowCallCount;
        this.totalCallCount = builder.totalCallCount;
        this.failureRate = builder.failureRate;
        this.slowCallRate = builder.slowCallRate;
        this.durationMillis = builder.durationMillis;
        this.exceptionClass = builder.exceptionClass;
        this.metadata = Collections.unmodifiableMap(new LinkedHashMap<>(builder.metadata));
    }

    public static Builder builder(CircuitBreakerEventType type, ResourceKey resourceKey) {
        return new Builder(type, resourceKey);
    }

    /** Unique id for this event instance. */
    public UUID eventId() {
        return eventId;
    }

    public CircuitBreakerEventType type() {
        return type;
    }

    public ResourceKey resourceKey() {
        return resourceKey;
    }

    /** Previous state; set for {@link CircuitBreakerEventType#STATE_CHANGED}. */
    public CircuitBreakerState oldState() {
        return oldState;
    }

    /** New state; set for {@link CircuitBreakerEventType#STATE_CHANGED}. */
    public CircuitBreakerState newState() {
        return newState;
    }

    public CircuitBreakerMode mode() {
        return mode;
    }

    public String reason() {
        return reason;
    }

    public Instant timestamp() {
        return timestamp;
    }

    /** Window failure count at event time. */
    public long failureCount() {
        return failureCount;
    }

    /** Window success count at event time. */
    public long successCount() {
        return successCount;
    }

    /** Window slow-call count at event time. */
    public long slowCallCount() {
        return slowCallCount;
    }

    /** Window total call count at event time. */
    public long totalCallCount() {
        return totalCallCount;
    }

    /** Failure rate (0–100) at event time. */
    public double failureRate() {
        return failureRate;
    }

    /** Slow-call rate (0–100) at event time. */
    public double slowCallRate() {
        return slowCallRate;
    }

    /** Completed call duration in milliseconds; {@code null} when not applicable. */
    public Long durationMillis() {
        return durationMillis;
    }

    /** Simple name of the exception class for failure events. */
    public String exceptionClass() {
        return exceptionClass;
    }

    /** Optional key-value context (for example DRY_RUN calibration config snapshots). */
    public Map<String, String> metadata() {
        return metadata;
    }

    public static final class Builder {
        private final UUID eventId = UUID.randomUUID();
        private final CircuitBreakerEventType type;
        private final ResourceKey resourceKey;
        private CircuitBreakerState oldState;
        private CircuitBreakerState newState;
        private CircuitBreakerMode mode = CircuitBreakerMode.LIVE;
        private String reason = "";
        private Instant timestamp = Instant.now();
        private long failureCount;
        private long successCount;
        private long slowCallCount;
        private long totalCallCount;
        private double failureRate;
        private double slowCallRate;
        private Long durationMillis;
        private String exceptionClass;
        private Map<String, String> metadata = Map.of();

        public Builder(CircuitBreakerEventType type, ResourceKey resourceKey) {
            this.type = Objects.requireNonNull(type);
            this.resourceKey = Objects.requireNonNull(resourceKey);
        }

        public Builder oldState(CircuitBreakerState oldState) {
            this.oldState = oldState;
            return this;
        }

        public Builder newState(CircuitBreakerState newState) {
            this.newState = newState;
            return this;
        }

        public Builder mode(CircuitBreakerMode mode) {
            this.mode = mode;
            return this;
        }

        public Builder reason(String reason) {
            this.reason = reason;
            return this;
        }

        public Builder timestamp(Instant timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder failureCount(long failureCount) {
            this.failureCount = failureCount;
            return this;
        }

        public Builder successCount(long successCount) {
            this.successCount = successCount;
            return this;
        }

        public Builder slowCallCount(long slowCallCount) {
            this.slowCallCount = slowCallCount;
            return this;
        }

        public Builder totalCallCount(long totalCallCount) {
            this.totalCallCount = totalCallCount;
            return this;
        }

        public Builder failureRate(double failureRate) {
            this.failureRate = failureRate;
            return this;
        }

        public Builder slowCallRate(double slowCallRate) {
            this.slowCallRate = slowCallRate;
            return this;
        }

        public Builder durationMillis(Long durationMillis) {
            this.durationMillis = durationMillis;
            return this;
        }

        public Builder exceptionClass(String exceptionClass) {
            this.exceptionClass = exceptionClass;
            return this;
        }

        public Builder metadata(Map<String, String> metadata) {
            this.metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
            return this;
        }

        public CircuitBreakerEvent build() {
            return new CircuitBreakerEvent(this);
        }
    }
}
