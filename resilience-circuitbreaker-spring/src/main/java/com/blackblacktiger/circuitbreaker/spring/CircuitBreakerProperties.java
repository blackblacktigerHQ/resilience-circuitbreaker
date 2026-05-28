package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Binds global circuit breaker defaults from {@code application.yml} / {@code application.properties}.
 */
@Validated
@ConfigurationProperties(prefix = "resilience.circuitbreaker")
public class CircuitBreakerProperties {

    private boolean enabled = true;
    private StoreType storeType = StoreType.MEMORY;
    @Valid
    private Defaults defaults = new Defaults();
    @Valid
    private Redis redis = new Redis();
    @Valid
    private Health health = new Health();
    @Valid
    private Metrics metrics = new Metrics();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public StoreType getStoreType() {
        return storeType;
    }

    public void setStoreType(StoreType storeType) {
        this.storeType = storeType;
    }

    public Defaults getDefaults() {
        return defaults;
    }

    public void setDefaults(Defaults defaults) {
        this.defaults = defaults;
    }

    public Redis getRedis() {
        return redis;
    }

    public void setRedis(Redis redis) {
        this.redis = redis;
    }

    public Health getHealth() {
        return health;
    }

    public void setHealth(Health health) {
        this.health = health;
    }

    public Metrics getMetrics() {
        return metrics;
    }

    public void setMetrics(Metrics metrics) {
        this.metrics = metrics;
    }

    public CircuitBreakerConfig toGlobalDefaultConfig() {
        return CircuitBreakerConfig.builder()
                .mode(defaults.getMode())
                .failureThresholdCount(defaults.getFailureThresholdCount())
                .minimumNumberOfCalls(defaults.getMinimumNumberOfCalls())
                .slidingWindowSizeInCalls(defaults.getSlidingWindowSizeInCalls())
                .failureRateThresholdPercent(defaults.getFailureRateThresholdPercent())
                .openStateDurationInSecs(defaults.getOpenStateDurationInSecs())
                .halfOpenMaxCallsCount(defaults.getHalfOpenMaxCallsCount())
                .halfOpenSuccessThresholdCount(defaults.getHalfOpenSuccessThresholdCount())
                .slowCallThresholdInSecs(defaults.getSlowCallThresholdInSecs())
                .slowCallRateThresholdPercent(defaults.getSlowCallRateThresholdPercent())
                .eventPublishingEnabled(defaults.isEventPublishingEnabled())
                .build();
    }

    public enum StoreType {
        MEMORY,
        REDIS
    }

    @Validated
    public static class Defaults {

        private CircuitBreakerMode mode = CircuitBreakerMode.LIVE;

        @Min(1)
        private int failureThresholdCount = CircuitBreakerConfig.DEFAULT_FAILURE_THRESHOLD_COUNT;

        @Min(1)
        private int minimumNumberOfCalls = CircuitBreakerConfig.DEFAULT_MINIMUM_NUMBER_OF_CALLS;

        @Min(1)
        private int slidingWindowSizeInCalls = CircuitBreakerConfig.DEFAULT_SLIDING_WINDOW_SIZE_IN_CALLS;

        @Min(0)
        @Max(100)
        private int failureRateThresholdPercent = CircuitBreakerConfig.DEFAULT_FAILURE_RATE_THRESHOLD_PERCENT;

        @Min(0)
        private long openStateDurationInSecs = CircuitBreakerConfig.DEFAULT_OPEN_STATE_DURATION_IN_SECS;

        @Min(1)
        private int halfOpenMaxCallsCount = CircuitBreakerConfig.DEFAULT_HALF_OPEN_MAX_CALLS_COUNT;

        @Min(1)
        private int halfOpenSuccessThresholdCount = CircuitBreakerConfig.DEFAULT_HALF_OPEN_SUCCESS_THRESHOLD_COUNT;

        @Min(0)
        private long slowCallThresholdInSecs = CircuitBreakerConfig.DEFAULT_SLOW_CALL_THRESHOLD_IN_SECS;

        @Min(0)
        @Max(100)
        private int slowCallRateThresholdPercent = CircuitBreakerConfig.DEFAULT_SLOW_CALL_RATE_THRESHOLD_PERCENT;

        private boolean eventPublishingEnabled = true;

        public CircuitBreakerMode getMode() {
            return mode;
        }

        public void setMode(CircuitBreakerMode mode) {
            this.mode = mode;
        }

        public int getFailureThresholdCount() {
            return failureThresholdCount;
        }

        public void setFailureThresholdCount(int failureThresholdCount) {
            this.failureThresholdCount = failureThresholdCount;
        }

        public int getMinimumNumberOfCalls() {
            return minimumNumberOfCalls;
        }

        public void setMinimumNumberOfCalls(int minimumNumberOfCalls) {
            this.minimumNumberOfCalls = minimumNumberOfCalls;
        }

        public int getSlidingWindowSizeInCalls() {
            return slidingWindowSizeInCalls;
        }

        public void setSlidingWindowSizeInCalls(int slidingWindowSizeInCalls) {
            this.slidingWindowSizeInCalls = slidingWindowSizeInCalls;
        }

        public int getFailureRateThresholdPercent() {
            return failureRateThresholdPercent;
        }

        public void setFailureRateThresholdPercent(int failureRateThresholdPercent) {
            this.failureRateThresholdPercent = failureRateThresholdPercent;
        }

        public long getOpenStateDurationInSecs() {
            return openStateDurationInSecs;
        }

        public void setOpenStateDurationInSecs(long openStateDurationInSecs) {
            this.openStateDurationInSecs = openStateDurationInSecs;
        }

        public int getHalfOpenMaxCallsCount() {
            return halfOpenMaxCallsCount;
        }

        public void setHalfOpenMaxCallsCount(int halfOpenMaxCallsCount) {
            this.halfOpenMaxCallsCount = halfOpenMaxCallsCount;
        }

        public int getHalfOpenSuccessThresholdCount() {
            return halfOpenSuccessThresholdCount;
        }

        public void setHalfOpenSuccessThresholdCount(int halfOpenSuccessThresholdCount) {
            this.halfOpenSuccessThresholdCount = halfOpenSuccessThresholdCount;
        }

        public long getSlowCallThresholdInSecs() {
            return slowCallThresholdInSecs;
        }

        public void setSlowCallThresholdInSecs(long slowCallThresholdInSecs) {
            this.slowCallThresholdInSecs = slowCallThresholdInSecs;
        }

        public int getSlowCallRateThresholdPercent() {
            return slowCallRateThresholdPercent;
        }

        public void setSlowCallRateThresholdPercent(int slowCallRateThresholdPercent) {
            this.slowCallRateThresholdPercent = slowCallRateThresholdPercent;
        }

        public boolean isEventPublishingEnabled() {
            return eventPublishingEnabled;
        }

        public void setEventPublishingEnabled(boolean eventPublishingEnabled) {
            this.eventPublishingEnabled = eventPublishingEnabled;
        }
    }

    @Validated
    public static class Redis {

        @NotBlank
        private String url = "redis://localhost:6379";

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }
    }

    public static class Health {

        private boolean enabled = true;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class Metrics {

        private boolean enabled = true;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
