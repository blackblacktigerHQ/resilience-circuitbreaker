package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowType;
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
                .failureCountThreshold(defaults.getFailureCountThreshold())
                .minimumNumberOfCalls(defaults.getMinimumNumberOfCalls())
                .slidingWindowType(defaults.getSlidingWindowType())
                .slidingWindowSizeInCalls(defaults.getSlidingWindowSizeInCalls())
                .slidingWindowDurationInSecs(defaults.getSlidingWindowDurationInSecs())
                .failureRateThresholdPercentage(defaults.getFailureRateThresholdPercentage())
                .openStateDurationInSecs(defaults.getOpenStateDurationInSecs())
                .halfOpenMaxCallsCount(defaults.getHalfOpenMaxCallsCount())
                .halfOpenSuccessThresholdCount(defaults.getHalfOpenSuccessThresholdCount())
                .slowCallThresholdInSecs(defaults.getSlowCallThresholdInSecs())
                .slowCallCountThreshold(defaults.getSlowCallCountThreshold())
                .slowCallRateThresholdPercentage(defaults.getSlowCallRateThresholdPercentage())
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

        private SlidingWindowType slidingWindowType = CircuitBreakerConfig.DEFAULT_SLIDING_WINDOW_TYPE;

        @Min(1)
        private int failureCountThreshold = CircuitBreakerConfig.DEFAULT_FAILURE_COUNT_THRESHOLD;

        @Min(1)
        private int minimumNumberOfCalls = CircuitBreakerConfig.DEFAULT_MINIMUM_NUMBER_OF_CALLS;

        @Min(1)
        private int slidingWindowSizeInCalls = CircuitBreakerConfig.DEFAULT_SLIDING_WINDOW_SIZE_IN_CALLS;

        @Min(1)
        private long slidingWindowDurationInSecs = CircuitBreakerConfig.DEFAULT_SLIDING_WINDOW_DURATION_IN_SECS;

        @Min(0)
        @Max(100)
        private int failureRateThresholdPercentage = CircuitBreakerConfig.DEFAULT_FAILURE_RATE_THRESHOLD_PERCENTAGE;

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
        private int slowCallRateThresholdPercentage = CircuitBreakerConfig.DEFAULT_SLOW_CALL_RATE_THRESHOLD_PERCENTAGE;

        private int slowCallCountThreshold = CircuitBreakerConfig.DEFAULT_SLOW_CALL_COUNT_THRESHOLD;

        private boolean eventPublishingEnabled = true;

        public CircuitBreakerMode getMode() {
            return mode;
        }

        public void setMode(CircuitBreakerMode mode) {
            this.mode = mode;
        }

        public SlidingWindowType getSlidingWindowType() {
            return slidingWindowType;
        }

        public void setSlidingWindowType(SlidingWindowType slidingWindowType) {
            this.slidingWindowType = slidingWindowType;
        }

        public int getFailureCountThreshold() {
            return failureCountThreshold;
        }

        public void setFailureCountThreshold(int failureCountThreshold) {
            this.failureCountThreshold = failureCountThreshold;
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

        public long getSlidingWindowDurationInSecs() {
            return slidingWindowDurationInSecs;
        }

        public void setSlidingWindowDurationInSecs(long slidingWindowDurationInSecs) {
            this.slidingWindowDurationInSecs = slidingWindowDurationInSecs;
        }

        public int getFailureRateThresholdPercentage() {
            return failureRateThresholdPercentage;
        }

        public void setFailureRateThresholdPercentage(int failureRateThresholdPercentage) {
            this.failureRateThresholdPercentage = failureRateThresholdPercentage;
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

        public int getSlowCallRateThresholdPercentage() {
            return slowCallRateThresholdPercentage;
        }

        public void setSlowCallRateThresholdPercentage(int slowCallRateThresholdPercentage) {
            this.slowCallRateThresholdPercentage = slowCallRateThresholdPercentage;
        }

        public int getSlowCallCountThreshold() {
            return slowCallCountThreshold;
        }

        public void setSlowCallCountThreshold(int slowCallCountThreshold) {
            this.slowCallCountThreshold = slowCallCountThreshold;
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

        /** Optional full URI override; when set, host/port/password are ignored. */
        private String url;

        @NotBlank
        private String host = "localhost";

        @Min(1)
        @Max(65535)
        private int port = 6379;

        private String username;

        private String password;

        @Min(0)
        private int database = 0;

        private boolean ssl;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getHost() {
            return host;
        }

        public void setHost(String host) {
            this.host = host;
        }

        public int getPort() {
            return port;
        }

        public void setPort(int port) {
            this.port = port;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public int getDatabase() {
            return database;
        }

        public void setDatabase(int database) {
            this.database = database;
        }

        public boolean isSsl() {
            return ssl;
        }

        public void setSsl(boolean ssl) {
            this.ssl = ssl;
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
