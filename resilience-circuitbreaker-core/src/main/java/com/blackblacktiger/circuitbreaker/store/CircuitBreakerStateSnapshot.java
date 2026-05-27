package com.blackblacktiger.circuitbreaker.store;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

import java.time.Duration;
import java.time.Instant;

/**
 * Snapshot of circuit breaker state for a resource.
 */
public final class CircuitBreakerStateSnapshot {

    private final ResourceKey resourceKey;
    private final CircuitBreakerState state;
    private final long failureCount;
    private final long successCount;
    private final long slowCallCount;
    private final long totalCallCount;
    private final long halfOpenAttemptCount;
    private final long halfOpenSuccessCount;
    private final Instant stateChangedAt;
    private final Instant openUntil;
    private final String lastTransitionReason;
    private final boolean[] slidingWindowOutcomes;
    private final boolean[] slidingWindowSlowFlags;
    private final int slidingWindowIndex;
    private final int slidingWindowFilled;

    private CircuitBreakerStateSnapshot(Builder builder) {
        this.resourceKey = builder.resourceKey;
        this.state = builder.state;
        this.failureCount = builder.failureCount;
        this.successCount = builder.successCount;
        this.slowCallCount = builder.slowCallCount;
        this.totalCallCount = builder.totalCallCount;
        this.halfOpenAttemptCount = builder.halfOpenAttemptCount;
        this.halfOpenSuccessCount = builder.halfOpenSuccessCount;
        this.stateChangedAt = builder.stateChangedAt;
        this.openUntil = builder.openUntil;
        this.lastTransitionReason = builder.lastTransitionReason;
        this.slidingWindowOutcomes = builder.slidingWindowOutcomes == null
                ? new boolean[0]
                : builder.slidingWindowOutcomes.clone();
        this.slidingWindowSlowFlags = builder.slidingWindowSlowFlags == null
                ? new boolean[0]
                : builder.slidingWindowSlowFlags.clone();
        this.slidingWindowIndex = builder.slidingWindowIndex;
        this.slidingWindowFilled = builder.slidingWindowFilled;
    }

    public static Builder builder(ResourceKey resourceKey) {
        return new Builder(resourceKey);
    }

    public static CircuitBreakerStateSnapshot initial(ResourceKey resourceKey, Instant now) {
        return builder(resourceKey)
                .state(CircuitBreakerState.CLOSED)
                .stateChangedAt(now)
                .lastTransitionReason("Initial state")
                .build();
    }

    public Builder toBuilder() {
        return new Builder(this);
    }

    public ResourceKey resourceKey() {
        return resourceKey;
    }

    public CircuitBreakerState state() {
        return state;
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

    public long halfOpenAttemptCount() {
        return halfOpenAttemptCount;
    }

    public long halfOpenSuccessCount() {
        return halfOpenSuccessCount;
    }

    public Instant stateChangedAt() {
        return stateChangedAt;
    }

    public Instant openUntil() {
        return openUntil;
    }

    public String lastTransitionReason() {
        return lastTransitionReason;
    }

    public boolean[] slidingWindowOutcomes() {
        return slidingWindowOutcomes.clone();
    }

    public boolean[] slidingWindowSlowFlags() {
        return slidingWindowSlowFlags.clone();
    }

    public int slidingWindowIndex() {
        return slidingWindowIndex;
    }

    public int slidingWindowFilled() {
        return slidingWindowFilled;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CircuitBreakerStateSnapshot that)) {
            return false;
        }
        return failureCount == that.failureCount
                && successCount == that.successCount
                && slowCallCount == that.slowCallCount
                && totalCallCount == that.totalCallCount
                && halfOpenAttemptCount == that.halfOpenAttemptCount
                && halfOpenSuccessCount == that.halfOpenSuccessCount
                && slidingWindowIndex == that.slidingWindowIndex
                && slidingWindowFilled == that.slidingWindowFilled
                && java.util.Objects.equals(resourceKey, that.resourceKey)
                && state == that.state
                && java.util.Objects.equals(stateChangedAt, that.stateChangedAt)
                && java.util.Objects.equals(openUntil, that.openUntil)
                && java.util.Objects.equals(lastTransitionReason, that.lastTransitionReason)
                && java.util.Arrays.equals(slidingWindowOutcomes, that.slidingWindowOutcomes)
                && java.util.Arrays.equals(slidingWindowSlowFlags, that.slidingWindowSlowFlags);
    }

    @Override
    public int hashCode() {
        int result = java.util.Objects.hash(
                resourceKey,
                state,
                failureCount,
                successCount,
                slowCallCount,
                totalCallCount,
                halfOpenAttemptCount,
                halfOpenSuccessCount,
                stateChangedAt,
                openUntil,
                lastTransitionReason,
                slidingWindowIndex,
                slidingWindowFilled);
        result = 31 * result + java.util.Arrays.hashCode(slidingWindowOutcomes);
        result = 31 * result + java.util.Arrays.hashCode(slidingWindowSlowFlags);
        return result;
    }

    public double failureRate() {
        if (totalCallCount == 0) {
            return 0.0;
        }
        return (failureCount * 100.0) / totalCallCount;
    }

    public double slowCallRate() {
        if (totalCallCount == 0) {
            return 0.0;
        }
        return (slowCallCount * 100.0) / totalCallCount;
    }

    public static final class Builder {
        private final ResourceKey resourceKey;
        private CircuitBreakerState state = CircuitBreakerState.CLOSED;
        private long failureCount;
        private long successCount;
        private long slowCallCount;
        private long totalCallCount;
        private long halfOpenAttemptCount;
        private long halfOpenSuccessCount;
        private Instant stateChangedAt;
        private Instant openUntil;
        private String lastTransitionReason = "";
        private boolean[] slidingWindowOutcomes = new boolean[0];
        private boolean[] slidingWindowSlowFlags = new boolean[0];
        private int slidingWindowIndex;
        private int slidingWindowFilled;

        public Builder(ResourceKey resourceKey) {
            this.resourceKey = resourceKey;
        }

        private Builder(CircuitBreakerStateSnapshot snapshot) {
            this.resourceKey = snapshot.resourceKey;
            this.state = snapshot.state;
            this.failureCount = snapshot.failureCount;
            this.successCount = snapshot.successCount;
            this.slowCallCount = snapshot.slowCallCount;
            this.totalCallCount = snapshot.totalCallCount;
            this.halfOpenAttemptCount = snapshot.halfOpenAttemptCount;
            this.halfOpenSuccessCount = snapshot.halfOpenSuccessCount;
            this.stateChangedAt = snapshot.stateChangedAt;
            this.openUntil = snapshot.openUntil;
            this.lastTransitionReason = snapshot.lastTransitionReason;
            this.slidingWindowOutcomes = snapshot.slidingWindowOutcomes.clone();
            this.slidingWindowSlowFlags = snapshot.slidingWindowSlowFlags.clone();
            this.slidingWindowIndex = snapshot.slidingWindowIndex;
            this.slidingWindowFilled = snapshot.slidingWindowFilled;
        }

        public Builder state(CircuitBreakerState state) {
            this.state = state;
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

        public Builder halfOpenAttemptCount(long halfOpenAttemptCount) {
            this.halfOpenAttemptCount = halfOpenAttemptCount;
            return this;
        }

        public Builder halfOpenSuccessCount(long halfOpenSuccessCount) {
            this.halfOpenSuccessCount = halfOpenSuccessCount;
            return this;
        }

        public Builder stateChangedAt(Instant stateChangedAt) {
            this.stateChangedAt = stateChangedAt;
            return this;
        }

        public Builder openUntil(Instant openUntil) {
            this.openUntil = openUntil;
            return this;
        }

        public Builder lastTransitionReason(String lastTransitionReason) {
            this.lastTransitionReason = lastTransitionReason;
            return this;
        }

        public Builder slidingWindowOutcomes(boolean[] slidingWindowOutcomes) {
            this.slidingWindowOutcomes = slidingWindowOutcomes == null ? new boolean[0] : slidingWindowOutcomes.clone();
            return this;
        }

        public Builder slidingWindowSlowFlags(boolean[] slidingWindowSlowFlags) {
            this.slidingWindowSlowFlags = slidingWindowSlowFlags == null ? new boolean[0] : slidingWindowSlowFlags.clone();
            return this;
        }

        public Builder slidingWindowIndex(int slidingWindowIndex) {
            this.slidingWindowIndex = slidingWindowIndex;
            return this;
        }

        public Builder slidingWindowFilled(int slidingWindowFilled) {
            this.slidingWindowFilled = slidingWindowFilled;
            return this;
        }

        public CircuitBreakerStateSnapshot build() {
            return new CircuitBreakerStateSnapshot(this);
        }
    }
}
