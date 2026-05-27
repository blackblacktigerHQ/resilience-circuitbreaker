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
 *   <li>{@code failureCount >= failureThreshold}</li>
 *   <li>{@code totalCallCount >= minimumNumberOfCalls} and
 *       {@code failureRate >= failureRateThresholdPercentage}</li>
 *   <li>{@code totalCallCount >= minimumNumberOfCalls} and
 *       {@code slowCallRate >= slowCallRateThresholdPercentage}</li>
 * </ul>
 *
 * <p>Failure and slow-call rates are computed from a sliding window of the most recent
 * {@link #slidingWindowSize()} calls.
 */
public final class CircuitBreakerConfig {

    /** Default absolute failure count that opens the circuit. */
    public static final int DEFAULT_FAILURE_THRESHOLD = 5;

    /** Default minimum calls required before rate-based opening is evaluated. */
    public static final int DEFAULT_MINIMUM_NUMBER_OF_CALLS = 10;

    /** Default number of recent calls tracked for rate calculations. */
    public static final int DEFAULT_SLIDING_WINDOW_SIZE = 100;

    /** Default failure-rate percentage (0–100) that can open the circuit. */
    public static final int DEFAULT_FAILURE_RATE_THRESHOLD_PERCENTAGE = 50;

    /** Default duration the circuit remains {@code OPEN} before moving to {@code HALF_OPEN}. */
    public static final Duration DEFAULT_OPEN_STATE_DURATION = Duration.ofSeconds(60);

    /** Default maximum trial calls allowed while {@code HALF_OPEN}. */
    public static final int DEFAULT_HALF_OPEN_MAX_CALLS = 3;

    /** Default successful trial calls required to close the circuit from {@code HALF_OPEN}. */
    public static final int DEFAULT_HALF_OPEN_SUCCESS_THRESHOLD = 2;

    /** Default call duration above which a call is counted as slow. */
    public static final Duration DEFAULT_SLOW_CALL_THRESHOLD = Duration.ofSeconds(2);

    /** Default slow-call rate percentage (0–100) that can open the circuit. */
    public static final int DEFAULT_SLOW_CALL_RATE_THRESHOLD_PERCENTAGE = 50;

    private final ResourceKey resourceKey;
    private final CircuitBreakerMode mode;
    private final int failureThreshold;
    private final int minimumNumberOfCalls;
    private final int slidingWindowSize;
    private final int failureRateThresholdPercentage;
    private final Duration openStateDuration;
    private final int halfOpenMaxCalls;
    private final int halfOpenSuccessThreshold;
    private final Duration slowCallThreshold;
    private final int slowCallRateThresholdPercentage;
    private final Set<Class<? extends Throwable>> permittedExceptions;
    private final Set<Class<? extends Throwable>> ignoredExceptions;
    private final boolean eventPublishingEnabled;

    private CircuitBreakerConfig(Builder builder) {
        this.resourceKey = builder.resourceKey;
        this.mode = builder.mode;
        this.failureThreshold = builder.failureThreshold;
        this.minimumNumberOfCalls = builder.minimumNumberOfCalls;
        this.slidingWindowSize = builder.slidingWindowSize;
        this.failureRateThresholdPercentage = builder.failureRateThresholdPercentage;
        this.openStateDuration = builder.openStateDuration;
        this.halfOpenMaxCalls = builder.halfOpenMaxCalls;
        this.halfOpenSuccessThreshold = builder.halfOpenSuccessThreshold;
        this.slowCallThreshold = builder.slowCallThreshold;
        this.slowCallRateThresholdPercentage = builder.slowCallRateThresholdPercentage;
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
    public int failureThreshold() {
        return failureThreshold;
    }

    /** Minimum calls before failure-rate or slow-call-rate thresholds are evaluated. */
    public int minimumNumberOfCalls() {
        return minimumNumberOfCalls;
    }

    /** Size of the sliding window used for rate calculations. */
    public int slidingWindowSize() {
        return slidingWindowSize;
    }

    /** Failure-rate percentage (0–100) that can open the circuit after {@link #minimumNumberOfCalls()}. */
    public int failureRateThresholdPercentage() {
        return failureRateThresholdPercentage;
    }

    /** Duration the circuit stays {@code OPEN} before transitioning to {@code HALF_OPEN}. */
    public Duration openStateDuration() {
        return openStateDuration;
    }

    /** Maximum trial calls permitted while {@code HALF_OPEN}. */
    public int halfOpenMaxCalls() {
        return halfOpenMaxCalls;
    }

    /** Successful trial calls required to return to {@code CLOSED} from {@code HALF_OPEN}. */
    public int halfOpenSuccessThreshold() {
        return halfOpenSuccessThreshold;
    }

    /** Call duration above which a completed call is recorded as slow. */
    public Duration slowCallThreshold() {
        return slowCallThreshold;
    }

    /** Slow-call rate percentage (0–100) that can open the circuit after {@link #minimumNumberOfCalls()}. */
    public int slowCallRateThresholdPercentage() {
        return slowCallRateThresholdPercentage;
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

    private static Set<Class<? extends Throwable>> copyExceptionSet(Set<Class<? extends Throwable>> source) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(source));
    }

    /** Builder for {@link CircuitBreakerConfig}. */
    public static final class Builder {
        private ResourceKey resourceKey;
        private CircuitBreakerMode mode = CircuitBreakerMode.LIVE;
        private int failureThreshold = DEFAULT_FAILURE_THRESHOLD;
        private int minimumNumberOfCalls = DEFAULT_MINIMUM_NUMBER_OF_CALLS;
        private int slidingWindowSize = DEFAULT_SLIDING_WINDOW_SIZE;
        private int failureRateThresholdPercentage = DEFAULT_FAILURE_RATE_THRESHOLD_PERCENTAGE;
        private Duration openStateDuration = DEFAULT_OPEN_STATE_DURATION;
        private int halfOpenMaxCalls = DEFAULT_HALF_OPEN_MAX_CALLS;
        private int halfOpenSuccessThreshold = DEFAULT_HALF_OPEN_SUCCESS_THRESHOLD;
        private Duration slowCallThreshold = DEFAULT_SLOW_CALL_THRESHOLD;
        private int slowCallRateThresholdPercentage = DEFAULT_SLOW_CALL_RATE_THRESHOLD_PERCENTAGE;
        private Set<Class<? extends Throwable>> permittedExceptions = new LinkedHashSet<>();
        private Set<Class<? extends Throwable>> ignoredExceptions = new LinkedHashSet<>();
        private boolean eventPublishingEnabled = true;

        public Builder() {
        }

        private Builder(CircuitBreakerConfig config) {
            this.resourceKey = config.resourceKey;
            this.mode = config.mode;
            this.failureThreshold = config.failureThreshold;
            this.minimumNumberOfCalls = config.minimumNumberOfCalls;
            this.slidingWindowSize = config.slidingWindowSize;
            this.failureRateThresholdPercentage = config.failureRateThresholdPercentage;
            this.openStateDuration = config.openStateDuration;
            this.halfOpenMaxCalls = config.halfOpenMaxCalls;
            this.halfOpenSuccessThreshold = config.halfOpenSuccessThreshold;
            this.slowCallThreshold = config.slowCallThreshold;
            this.slowCallRateThresholdPercentage = config.slowCallRateThresholdPercentage;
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
         * Default: {@link #DEFAULT_FAILURE_THRESHOLD}.
         */
        public Builder failureThreshold(int failureThreshold) {
            this.failureThreshold = failureThreshold;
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
         * Sets the sliding window size for failure-rate and slow-call-rate calculations.
         * Default: {@link #DEFAULT_SLIDING_WINDOW_SIZE}.
         */
        public Builder slidingWindowSize(int slidingWindowSize) {
            this.slidingWindowSize = slidingWindowSize;
            return this;
        }

        /**
         * Sets the failure-rate percentage (0–100) that can open the circuit once
         * {@link #minimumNumberOfCalls(int)} is reached.
         * Default: {@link #DEFAULT_FAILURE_RATE_THRESHOLD_PERCENTAGE}.
         */
        public Builder failureRateThresholdPercentage(int failureRateThresholdPercentage) {
            this.failureRateThresholdPercentage = failureRateThresholdPercentage;
            return this;
        }

        /**
         * Sets how long the circuit remains {@code OPEN} before moving to {@code HALF_OPEN}.
         * Default: {@link #DEFAULT_OPEN_STATE_DURATION}.
         */
        public Builder openStateDuration(Duration openStateDuration) {
            this.openStateDuration = openStateDuration;
            return this;
        }

        /**
         * Sets the maximum number of trial calls allowed while {@code HALF_OPEN}.
         * Default: {@link #DEFAULT_HALF_OPEN_MAX_CALLS}.
         */
        public Builder halfOpenMaxCalls(int halfOpenMaxCalls) {
            this.halfOpenMaxCalls = halfOpenMaxCalls;
            return this;
        }

        /**
         * Sets the number of successful trial calls required to close the circuit from {@code HALF_OPEN}.
         * Default: {@link #DEFAULT_HALF_OPEN_SUCCESS_THRESHOLD}.
         */
        public Builder halfOpenSuccessThreshold(int halfOpenSuccessThreshold) {
            this.halfOpenSuccessThreshold = halfOpenSuccessThreshold;
            return this;
        }

        /**
         * Sets the duration above which a completed call is counted as slow.
         * Default: {@link #DEFAULT_SLOW_CALL_THRESHOLD}.
         */
        public Builder slowCallThreshold(Duration slowCallThreshold) {
            this.slowCallThreshold = slowCallThreshold;
            return this;
        }

        /**
         * Sets the slow-call rate percentage (0–100) that can open the circuit once
         * {@link #minimumNumberOfCalls(int)} is reached.
         * Default: {@link #DEFAULT_SLOW_CALL_RATE_THRESHOLD_PERCENTAGE}.
         */
        public Builder slowCallRateThresholdPercentage(int slowCallRateThresholdPercentage) {
            this.slowCallRateThresholdPercentage = slowCallRateThresholdPercentage;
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
            return new CircuitBreakerConfig(this);
        }
    }
}
