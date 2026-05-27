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
 * Immutable circuit breaker event emitted to publishers.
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

    public UUID eventId() {
        return eventId;
    }

    public CircuitBreakerEventType type() {
        return type;
    }

    public ResourceKey resourceKey() {
        return resourceKey;
    }

    public CircuitBreakerState oldState() {
        return oldState;
    }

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

    public long failureCount() {
        return failureCount;
    }

    public long successCount() {
        return successCount;
    }

    public long slowCallCount() {
        return slowCallCount;
    }

    public long totalCallCount() {
        return totalCallCount;
    }

    public double failureRate() {
        return failureRate;
    }

    public double slowCallRate() {
        return slowCallRate;
    }

    public Long durationMillis() {
        return durationMillis;
    }

    public String exceptionClass() {
        return exceptionClass;
    }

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
