package com.blackblacktiger.circuitbreaker.store;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowMetrics;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowSnapshot;

import java.time.Instant;
import java.util.Objects;

/**
 * Point-in-time view of circuit breaker state for one resource.
 *
 * <p>Counter semantics depend on {@link #state()}:
 * <ul>
 *   <li>{@link com.blackblacktiger.circuitbreaker.core.CircuitBreakerState#CLOSED CLOSED} —
 *       {@code failureCount}, {@code successCount}, {@code slowCallCount}, and {@code totalCallCount}
 *       mirror the sliding window; {@link #slidingWindow()} holds window storage.</li>
 *   <li>{@link com.blackblacktiger.circuitbreaker.core.CircuitBreakerState#HALF_OPEN HALF_OPEN} —
 *       {@code halfOpenAttemptCount} and {@code halfOpenSuccessCount} track trial calls; window
 *       counters are not updated.</li>
 *   <li>{@link com.blackblacktiger.circuitbreaker.core.CircuitBreakerState#OPEN OPEN} —
 *       {@code openUntil} defines when the circuit may move to HALF_OPEN; call counters are unchanged.</li>
 * </ul>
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
    private final SlidingWindowSnapshot slidingWindow;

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
        this.slidingWindow = builder.slidingWindow;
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

    /** Failures in the current sliding window (CLOSED) or last window snapshot before transition. */
    public long failureCount() {
        return failureCount;
    }

    /** Successes in the current sliding window. */
    public long successCount() {
        return successCount;
    }

    /** Slow calls in the current sliding window. */
    public long slowCallCount() {
        return slowCallCount;
    }

    /** Total completed calls represented by the window counters. */
    public long totalCallCount() {
        return totalCallCount;
    }

    /** Trial calls attempted while HALF_OPEN. */
    public long halfOpenAttemptCount() {
        return halfOpenAttemptCount;
    }

    /** Successful trial calls while HALF_OPEN. */
    public long halfOpenSuccessCount() {
        return halfOpenSuccessCount;
    }

    /** When the circuit last entered {@link #state()}. */
    public Instant stateChangedAt() {
        return stateChangedAt;
    }

    /** While OPEN, instant after which the circuit may transition to HALF_OPEN; otherwise {@code null}. */
    public Instant openUntil() {
        return openUntil;
    }

    /** Reason recorded for the most recent state transition. */
    public String lastTransitionReason() {
        return lastTransitionReason;
    }

    /** Sliding-window payload while CLOSED; {@code null} after a window reset or before the first CLOSED call. */
    public SlidingWindowSnapshot slidingWindow() {
        return slidingWindow;
    }

    /** Failure rate (0–100) derived from {@link #failureCount()} and {@link #totalCallCount()}. */
    public double failureRate() {
        return SlidingWindowMetrics.ratePercentage(failureCount, totalCallCount);
    }

    /** Slow-call rate (0–100) derived from {@link #slowCallCount()} and {@link #totalCallCount()}. */
    public double slowCallRate() {
        return SlidingWindowMetrics.ratePercentage(slowCallCount, totalCallCount);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof CircuitBreakerStateSnapshot that)) {
            return false;
        }
        return failureCount == that.failureCount
                && successCount == that.successCount
                && slowCallCount == that.slowCallCount
                && totalCallCount == that.totalCallCount
                && halfOpenAttemptCount == that.halfOpenAttemptCount
                && halfOpenSuccessCount == that.halfOpenSuccessCount
                && Objects.equals(resourceKey, that.resourceKey)
                && state == that.state
                && Objects.equals(stateChangedAt, that.stateChangedAt)
                && Objects.equals(openUntil, that.openUntil)
                && Objects.equals(lastTransitionReason, that.lastTransitionReason)
                && Objects.equals(slidingWindow, that.slidingWindow);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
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
                slidingWindow);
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
        private SlidingWindowSnapshot slidingWindow;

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
            this.slidingWindow = snapshot.slidingWindow;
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

        public Builder slidingWindow(SlidingWindowSnapshot slidingWindow) {
            this.slidingWindow = slidingWindow;
            return this;
        }

        public CircuitBreakerStateSnapshot build() {
            return new CircuitBreakerStateSnapshot(this);
        }
    }
}
