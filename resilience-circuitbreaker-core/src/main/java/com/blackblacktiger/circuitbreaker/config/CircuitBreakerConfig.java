package com.blackblacktiger.circuitbreaker.config;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable configuration for a resource-level circuit breaker.
 *
 * <p>Obtain instances via {@link #builder()} or {@link #globalDefaults()}. Use
 * {@link CircuitBreakerConfigRepository} to supply global defaults and per-resource overrides.
 *
 * <p>While {@code CLOSED}, the circuit opens when <em>any</em> of the following is true:
 * <ul>
 *   <li>{@code failureCount >= failureThresholdCount}</li>
 *   <li>{@code totalCallCount >= minimumNumberOfCalls} and
 *       {@code failureRate >= failureRateThresholdPercent}</li>
 *   <li>{@code totalCallCount >= minimumNumberOfCalls} and
 *       {@code slowCallRate >= slowCallRateThresholdPercent}</li>
 * </ul>
 *
 * <p>Failure and slow-call rates are computed from a sliding window of the most recent
 * {@link #slidingWindowSizeInCalls()} calls.
 */
public final class CircuitBreakerConfig {

    /** Default absolute failure count that opens the circuit. */
    public static final int DEFAULT_FAILURE_THRESHOLD_COUNT = 5;

    /** Default minimum calls required before rate-based opening is evaluated. */
    public static final int DEFAULT_MINIMUM_NUMBER_OF_CALLS = 10;

    /** Default number of recent calls tracked for rate calculations. */
    public static final int DEFAULT_SLIDING_WINDOW_SIZE_IN_CALLS = 100;

    /** Default failure-rate threshold (0–100 percent) that can open the circuit. */
    public static final int DEFAULT_FAILURE_RATE_THRESHOLD_PERCENT = 50;

    /** Default duration in seconds the circuit remains {@code OPEN} before moving to {@code HALF_OPEN}. */
    public static final int DEFAULT_OPEN_STATE_DURATION_IN_SECS = 60;

    /** Default maximum trial calls allowed while {@code HALF_OPEN}. */
    public static final int DEFAULT_HALF_OPEN_MAX_CALLS_COUNT = 3;

    /** Default successful trial calls required to close the circuit from {@code HALF_OPEN}. */
    public static final int DEFAULT_HALF_OPEN_SUCCESS_THRESHOLD_COUNT = 2;

    /** Default call duration in seconds above which a call is counted as slow. */
    public static final int DEFAULT_SLOW_CALL_THRESHOLD_IN_SECS = 2;

    /** Default slow-call rate threshold (0–100 percent) that can open the circuit. */
    public static final int DEFAULT_SLOW_CALL_RATE_THRESHOLD_PERCENT = 50;

    /** {@link #openStateDuration()} default as a {@link Duration}. */
    public static final Duration DEFAULT_OPEN_STATE_DURATION =
            Duration.ofSeconds(DEFAULT_OPEN_STATE_DURATION_IN_SECS);

    /** {@link #slowCallThreshold()} default as a {@link Duration}. */
    public static final Duration DEFAULT_SLOW_CALL_THRESHOLD =
            Duration.ofSeconds(DEFAULT_SLOW_CALL_THRESHOLD_IN_SECS);

    private final ResourceKey resourceKey;
    private final CircuitBreakerMode mode;
    private final int failureThresholdCount;
    private final int minimumNumberOfCalls;
    private final int slidingWindowSizeInCalls;
    private final int failureRateThresholdPercent;
    private final Duration openStateDuration;
    private final int halfOpenMaxCallsCount;
    private final int halfOpenSuccessThresholdCount;
    private final Duration slowCallThreshold;
    private final int slowCallRateThresholdPercent;
    private final Set<Class<? extends Throwable>> permittedExceptions;
    private final Set<Class<? extends Throwable>> ignoredExceptions;
    private final boolean eventPublishingEnabled;

    private CircuitBreakerConfig(Builder builder) {
        this.resourceKey = builder.resourceKey;
        this.mode = builder.mode;
        this.failureThresholdCount = builder.failureThresholdCount;
        this.minimumNumberOfCalls = builder.minimumNumberOfCalls;
        this.slidingWindowSizeInCalls = builder.slidingWindowSizeInCalls;
        this.failureRateThresholdPercent = builder.failureRateThresholdPercent;
        this.openStateDuration = builder.openStateDuration;
        this.halfOpenMaxCallsCount = builder.halfOpenMaxCallsCount;
        this.halfOpenSuccessThresholdCount = builder.halfOpenSuccessThresholdCount;
        this.slowCallThreshold = builder.slowCallThreshold;
        this.slowCallRateThresholdPercent = builder.slowCallRateThresholdPercent;
        this.permittedExceptions = copyExceptionSet(builder.permittedExceptions);
        this.ignoredExceptions = copyExceptionSet(builder.ignoredExceptions);
        this.eventPublishingEnabled = builder.eventPublishingEnabled;
    }

    /** Creates a new builder initialized with library defaults. */
    public static Builder builder() {
        return new Builder();
    }

    /** Returns a config instance using all default values. */
    public static CircuitBreakerConfig globalDefaults() {
        return builder().build();
    }

    /** Returns a builder pre-populated with this config's values. */
    public Builder toBuilder() {
        return new Builder(this);
    }

    /** Resource key this config applies to, or {@code null} for template configs. */
    public ResourceKey resourceKey() {
        return resourceKey;
    }

    /** Whether decisions are enforced ({@link CircuitBreakerMode#LIVE}) or observed only ({@link CircuitBreakerMode#DRY_RUN}). */
    public CircuitBreakerMode mode() {
        return mode;
    }

    /** Absolute failure count that opens the circuit while {@code CLOSED}. */
    public int failureThresholdCount() {
        return failureThresholdCount;
    }

    /** Minimum calls before failure-rate or slow-call-rate thresholds are evaluated. */
    public int minimumNumberOfCalls() {
        return minimumNumberOfCalls;
    }

    /** Size of the sliding window used for rate calculations, in calls. */
    public int slidingWindowSizeInCalls() {
        return slidingWindowSizeInCalls;
    }

    /** Failure-rate threshold (0–100 percent) after {@link #minimumNumberOfCalls()}. */
    public int failureRateThresholdPercent() {
        return failureRateThresholdPercent;
    }

    /** Duration the circuit stays {@code OPEN} before transitioning to {@code HALF_OPEN}. */
    public Duration openStateDuration() {
        return openStateDuration;
    }

    /** {@link #openStateDuration()} expressed in whole seconds. */
    public long openStateDurationInSecs() {
        return openStateDuration.getSeconds();
    }

    /** Maximum trial calls permitted while {@code HALF_OPEN}. */
    public int halfOpenMaxCallsCount() {
        return halfOpenMaxCallsCount;
    }

    /** Successful trial calls required to return to {@code CLOSED} from {@code HALF_OPEN}. */
    public int halfOpenSuccessThresholdCount() {
        return halfOpenSuccessThresholdCount;
    }

    /** Call duration above which a completed call is recorded as slow. */
    public Duration slowCallThreshold() {
        return slowCallThreshold;
    }

    /** {@link #slowCallThreshold()} expressed in whole seconds. */
    public long slowCallThresholdInSecs() {
        return slowCallThreshold.getSeconds();
    }

    /** Slow-call rate threshold (0–100 percent) after {@link #minimumNumberOfCalls()}. */
    public int slowCallRateThresholdPercent() {
        return slowCallRateThresholdPercent;
    }

    /**
     * When non-empty, only exceptions assignable to these types count as failures.
     * When empty, every non-ignored exception counts as a failure.
     */
    public Set<Class<? extends Throwable>> permittedExceptions() {
        return permittedExceptions;
    }

    /** Exceptions that never count as circuit breaker failures. */
    public Set<Class<? extends Throwable>> ignoredExceptions() {
        return ignoredExceptions;
    }

    /** Whether {@link com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventPublisher} receives events. */
    public boolean eventPublishingEnabled() {
        return eventPublishingEnabled;
    }

    /**
     * Returns whether the given throwable should increment failure metrics and can open the circuit.
     *
     * <p>Ignored exceptions never count. When {@link #permittedExceptions()} is empty, all other
     * exceptions count. When non-empty, only matching permitted exceptions count.
     */
    public boolean countsAsFailure(Throwable throwable) {
        if (throwable == null) {
            return false;
        }
        if (matchesAny(throwable, ignoredExceptions)) {
            return false;
        }
        if (permittedExceptions.isEmpty()) {
            return true;
        }
        return matchesAny(throwable, permittedExceptions);
    }

    private static boolean matchesAny(Throwable throwable, Iterable<Class<? extends Throwable>> types) {
        for (Class<? extends Throwable> type : types) {
            if (type.isInstance(throwable)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof CircuitBreakerConfig other)) {
            return false;
        }
        return eventPublishingEnabled == other.eventPublishingEnabled
                && failureThresholdCount == other.failureThresholdCount
                && minimumNumberOfCalls == other.minimumNumberOfCalls
                && slidingWindowSizeInCalls == other.slidingWindowSizeInCalls
                && failureRateThresholdPercent == other.failureRateThresholdPercent
                && halfOpenMaxCallsCount == other.halfOpenMaxCallsCount
                && halfOpenSuccessThresholdCount == other.halfOpenSuccessThresholdCount
                && slowCallRateThresholdPercent == other.slowCallRateThresholdPercent
                && Objects.equals(resourceKey, other.resourceKey)
                && mode == other.mode
                && Objects.equals(openStateDuration, other.openStateDuration)
                && Objects.equals(slowCallThreshold, other.slowCallThreshold)
                && Objects.equals(permittedExceptions, other.permittedExceptions)
                && Objects.equals(ignoredExceptions, other.ignoredExceptions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                resourceKey,
                mode,
                failureThresholdCount,
                minimumNumberOfCalls,
                slidingWindowSizeInCalls,
                failureRateThresholdPercent,
                openStateDuration,
                halfOpenMaxCallsCount,
                halfOpenSuccessThresholdCount,
                slowCallThreshold,
                slowCallRateThresholdPercent,
                permittedExceptions,
                ignoredExceptions,
                eventPublishingEnabled);
    }

    @Override
    public String toString() {
        return "CircuitBreakerConfig{"
                + "resourceKey=" + resourceKey
                + ", mode=" + mode
                + ", failureThresholdCount=" + failureThresholdCount
                + ", minimumNumberOfCalls=" + minimumNumberOfCalls
                + ", slidingWindowSizeInCalls=" + slidingWindowSizeInCalls
                + ", failureRateThresholdPercent=" + failureRateThresholdPercent
                + ", openStateDurationInSecs=" + openStateDurationInSecs()
                + ", halfOpenMaxCallsCount=" + halfOpenMaxCallsCount
                + ", halfOpenSuccessThresholdCount=" + halfOpenSuccessThresholdCount
                + ", slowCallThresholdInSecs=" + slowCallThresholdInSecs()
                + ", slowCallRateThresholdPercent=" + slowCallRateThresholdPercent
                + ", eventPublishingEnabled=" + eventPublishingEnabled
                + '}';
    }

    private static Set<Class<? extends Throwable>> copyExceptionSet(Set<Class<? extends Throwable>> source) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(source));
    }

    /** Builder for {@link CircuitBreakerConfig}. */
    public static final class Builder {
        private ResourceKey resourceKey;
        private CircuitBreakerMode mode = CircuitBreakerMode.LIVE;
        private int failureThresholdCount = DEFAULT_FAILURE_THRESHOLD_COUNT;
        private int minimumNumberOfCalls = DEFAULT_MINIMUM_NUMBER_OF_CALLS;
        private int slidingWindowSizeInCalls = DEFAULT_SLIDING_WINDOW_SIZE_IN_CALLS;
        private int failureRateThresholdPercent = DEFAULT_FAILURE_RATE_THRESHOLD_PERCENT;
        private Duration openStateDuration = DEFAULT_OPEN_STATE_DURATION;
        private int halfOpenMaxCallsCount = DEFAULT_HALF_OPEN_MAX_CALLS_COUNT;
        private int halfOpenSuccessThresholdCount = DEFAULT_HALF_OPEN_SUCCESS_THRESHOLD_COUNT;
        private Duration slowCallThreshold = DEFAULT_SLOW_CALL_THRESHOLD;
        private int slowCallRateThresholdPercent = DEFAULT_SLOW_CALL_RATE_THRESHOLD_PERCENT;
        private Set<Class<? extends Throwable>> permittedExceptions = new LinkedHashSet<>();
        private Set<Class<? extends Throwable>> ignoredExceptions = new LinkedHashSet<>();
        private boolean eventPublishingEnabled = true;

        public Builder() {
        }

        private Builder(CircuitBreakerConfig config) {
            this.resourceKey = config.resourceKey;
            this.mode = config.mode;
            this.failureThresholdCount = config.failureThresholdCount;
            this.minimumNumberOfCalls = config.minimumNumberOfCalls;
            this.slidingWindowSizeInCalls = config.slidingWindowSizeInCalls;
            this.failureRateThresholdPercent = config.failureRateThresholdPercent;
            this.openStateDuration = config.openStateDuration;
            this.halfOpenMaxCallsCount = config.halfOpenMaxCallsCount;
            this.halfOpenSuccessThresholdCount = config.halfOpenSuccessThresholdCount;
            this.slowCallThreshold = config.slowCallThreshold;
            this.slowCallRateThresholdPercent = config.slowCallRateThresholdPercent;
            this.permittedExceptions = new LinkedHashSet<>(config.permittedExceptions);
            this.ignoredExceptions = new LinkedHashSet<>(config.ignoredExceptions);
            this.eventPublishingEnabled = config.eventPublishingEnabled;
        }

        /** Associates this config with a specific resource key (usually set by the repository). */
        public Builder resourceKey(ResourceKey resourceKey) {
            this.resourceKey = resourceKey;
            return this;
        }

        /**
         * Sets LIVE (enforce blocking) or DRY_RUN (observe only, never block).
         * Spring {@code @CircuitProtected} can override mode per method.
         */
        public Builder mode(CircuitBreakerMode mode) {
            this.mode = Objects.requireNonNull(mode);
            return this;
        }

        /**
         * Sets the absolute failure count that opens the circuit while {@code CLOSED}.
         * Default: {@link #DEFAULT_FAILURE_THRESHOLD_COUNT}.
         */
        public Builder failureThresholdCount(int failureThresholdCount) {
            this.failureThresholdCount = failureThresholdCount;
            return this;
        }

        /**
         * Sets the minimum number of recorded calls before rate-based opening rules apply.
         * Default: {@link #DEFAULT_MINIMUM_NUMBER_OF_CALLS}.
         */
        public Builder minimumNumberOfCalls(int minimumNumberOfCalls) {
            this.minimumNumberOfCalls = minimumNumberOfCalls;
            return this;
        }

        /**
         * Sets the sliding window size for failure-rate and slow-call-rate calculations, in calls.
         * Default: {@link #DEFAULT_SLIDING_WINDOW_SIZE_IN_CALLS}.
         */
        public Builder slidingWindowSizeInCalls(int slidingWindowSizeInCalls) {
            this.slidingWindowSizeInCalls = slidingWindowSizeInCalls;
            return this;
        }

        /**
         * Sets the failure-rate threshold (0–100 percent) once {@link #minimumNumberOfCalls(int)} is reached.
         * Default: {@link #DEFAULT_FAILURE_RATE_THRESHOLD_PERCENT}.
         */
        public Builder failureRateThresholdPercent(int failureRateThresholdPercent) {
            this.failureRateThresholdPercent = failureRateThresholdPercent;
            return this;
        }

        /**
         * Sets how long the circuit remains {@code OPEN} before moving to {@code HALF_OPEN}.
         * Default: {@link #DEFAULT_OPEN_STATE_DURATION_IN_SECS} seconds.
         */
        public Builder openStateDurationInSecs(long openStateDurationInSecs) {
            this.openStateDuration = Duration.ofSeconds(openStateDurationInSecs);
            return this;
        }

        /**
         * Sets how long the circuit remains {@code OPEN} before moving to {@code HALF_OPEN}.
         * Use {@link #openStateDurationInSecs(long)} when configuring in whole seconds.
         */
        public Builder openStateDuration(Duration openStateDuration) {
            this.openStateDuration = openStateDuration;
            return this;
        }

        /**
         * Sets the maximum number of trial calls allowed while {@code HALF_OPEN}.
         * Default: {@link #DEFAULT_HALF_OPEN_MAX_CALLS_COUNT}.
         */
        public Builder halfOpenMaxCallsCount(int halfOpenMaxCallsCount) {
            this.halfOpenMaxCallsCount = halfOpenMaxCallsCount;
            return this;
        }

        /**
         * Sets the number of successful trial calls required to close the circuit from {@code HALF_OPEN}.
         * Default: {@link #DEFAULT_HALF_OPEN_SUCCESS_THRESHOLD_COUNT}.
         */
        public Builder halfOpenSuccessThresholdCount(int halfOpenSuccessThresholdCount) {
            this.halfOpenSuccessThresholdCount = halfOpenSuccessThresholdCount;
            return this;
        }

        /**
         * Sets the duration in seconds above which a completed call is counted as slow.
         * Default: {@link #DEFAULT_SLOW_CALL_THRESHOLD_IN_SECS} seconds.
         */
        public Builder slowCallThresholdInSecs(long slowCallThresholdInSecs) {
            this.slowCallThreshold = Duration.ofSeconds(slowCallThresholdInSecs);
            return this;
        }

        /**
         * Sets the duration above which a completed call is counted as slow.
         * Use {@link #slowCallThresholdInSecs(long)} when configuring in whole seconds.
         */
        public Builder slowCallThreshold(Duration slowCallThreshold) {
            this.slowCallThreshold = slowCallThreshold;
            return this;
        }

        /**
         * Sets the slow-call rate threshold (0–100 percent) once {@link #minimumNumberOfCalls(int)} is reached.
         * Default: {@link #DEFAULT_SLOW_CALL_RATE_THRESHOLD_PERCENT}.
         */
        public Builder slowCallRateThresholdPercent(int slowCallRateThresholdPercent) {
            this.slowCallRateThresholdPercent = slowCallRateThresholdPercent;
            return this;
        }

        /**
         * Restricts which exceptions count as failures. When empty (default), all non-ignored
         * exceptions count. When set, only exceptions assignable to these types count.
         */
        @SafeVarargs
        public final Builder permittedExceptions(Class<? extends Throwable>... exceptions) {
            this.permittedExceptions = new LinkedHashSet<>(List.of(exceptions));
            return this;
        }

        /** Exceptions that are never recorded as failures and never open the circuit. */
        @SafeVarargs
        public final Builder ignoredExceptions(Class<? extends Throwable>... exceptions) {
            this.ignoredExceptions = new LinkedHashSet<>(List.of(exceptions));
            return this;
        }

        /** Enables or disables publishing of circuit breaker events. Default: {@code true}. */
        public Builder eventPublishingEnabled(boolean eventPublishingEnabled) {
            this.eventPublishingEnabled = eventPublishingEnabled;
            return this;
        }

        /** Builds an immutable {@link CircuitBreakerConfig}. */
        public CircuitBreakerConfig build() {
            validate();
            return new CircuitBreakerConfig(this);
        }

        private void validate() {
            requireAtLeast(failureThresholdCount, 1, "failureThresholdCount");
            requireAtLeast(minimumNumberOfCalls, 1, "minimumNumberOfCalls");
            requireAtLeast(slidingWindowSizeInCalls, 1, "slidingWindowSizeInCalls");
            requirePercent(failureRateThresholdPercent, "failureRateThresholdPercent");
            requireAtLeast(halfOpenMaxCallsCount, 1, "halfOpenMaxCallsCount");
            requireAtLeast(halfOpenSuccessThresholdCount, 1, "halfOpenSuccessThresholdCount");
            requirePercent(slowCallRateThresholdPercent, "slowCallRateThresholdPercent");
            requireNonNegativeDuration(openStateDuration, "openStateDuration");
            requireNonNegativeDuration(slowCallThreshold, "slowCallThreshold");
            if (halfOpenSuccessThresholdCount > halfOpenMaxCallsCount) {
                throw new IllegalArgumentException(
                        "halfOpenSuccessThresholdCount must be <= halfOpenMaxCallsCount");
            }
        }

        private static void requireAtLeast(int value, int minimum, String fieldName) {
            if (value < minimum) {
                throw new IllegalArgumentException(fieldName + " must be >= " + minimum);
            }
        }

        private static void requirePercent(int value, String fieldName) {
            if (value < 0 || value > 100) {
                throw new IllegalArgumentException(fieldName + " must be between 0 and 100");
            }
        }

        private static void requireNonNegativeDuration(Duration duration, String fieldName) {
            Objects.requireNonNull(duration, fieldName);
            if (duration.isNegative()) {
                throw new IllegalArgumentException(fieldName + " must not be negative");
            }
        }
    }
}
