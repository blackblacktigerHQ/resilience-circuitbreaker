package com.blackblacktiger.circuitbreaker;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowMetrics;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowSnapshot;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.INITIAL_INSTANT;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.countBasedWindowConfig;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class CountBasedSlidingWindowTest {

    private static final int WINDOW_SIZE = 3;

    @Test
    void evictsOldestCallsWhenWindowIsFull() {
        // Given a count-based window with room for three calls
        CircuitBreakerConfig config = countBasedWindowConfig(WINDOW_SIZE);
        SlidingWindowSnapshot window = SlidingWindowSupport.initialWindow(config);

        // When four calls are recorded
        window = SlidingWindowSupport.recordClosedCall(window, INITIAL_INSTANT, false, false, config);
        window = SlidingWindowSupport.recordClosedCall(window, INITIAL_INSTANT, true, false, config);
        window = SlidingWindowSupport.recordClosedCall(window, INITIAL_INSTANT, true, false, config);
        window = SlidingWindowSupport.recordClosedCall(window, INITIAL_INSTANT, true, false, config);
        SlidingWindowMetrics metrics = SlidingWindowSupport.metrics(window, INITIAL_INSTANT, config);

        // Then only the newest three calls remain and the oldest failure is evicted
        assertThat(metrics.totalCalls()).isEqualTo(WINDOW_SIZE);
        assertThat(metrics.failureCalls()).isZero();
        assertThat(metrics.successCalls()).isEqualTo(WINDOW_SIZE);
    }
}
