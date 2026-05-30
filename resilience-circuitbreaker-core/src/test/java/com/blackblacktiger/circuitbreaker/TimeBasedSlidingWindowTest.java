package com.blackblacktiger.circuitbreaker;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.support.TestClock;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowMetrics;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowSnapshot;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.INITIAL_INSTANT;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.TIME_WINDOW_DURATION;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.timeBasedWindowConfig;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class TimeBasedSlidingWindowTest {

    @Test
    void evictsExpiredCallsUsingControlledClock() {
        // Given a time-based window and two calls at different times
        CircuitBreakerConfig config = timeBasedWindowConfig();
        TestClock clock = new TestClock(INITIAL_INSTANT);
        SlidingWindowSnapshot window = SlidingWindowSupport.initialWindow(config);
        window = SlidingWindowSupport.recordClosedCall(window, clock.now(), false, false, config);

        clock.advance(TIME_WINDOW_DURATION.dividedBy(2));
        window = SlidingWindowSupport.recordClosedCall(window, clock.now(), true, false, config);

        // When time advances beyond the window duration and the window is refreshed
        clock.advance(TIME_WINDOW_DURATION);
        window = SlidingWindowSupport.refreshTimeBasedWindow(window, clock.now(), config);
        SlidingWindowMetrics metrics = SlidingWindowSupport.metrics(window, clock.now(), config);

        // Then only the non-expired call remains
        assertThat(metrics.totalCalls()).isEqualTo(1);
        assertThat(metrics.successCalls()).isEqualTo(1);
        assertThat(metrics.failureCalls()).isZero();
    }
}
