package com.blackblacktiger.circuitbreaker;

import com.blackblacktiger.circuitbreaker.core.CircuitBreaker;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.ABSOLUTE_FAILURE_THRESHOLD;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.HALF_OPEN_SUCCESS_THRESHOLD;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.MINIMUM_NUMBER_OF_CALLS;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.OPEN_STATE_DURATION;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.FAST_SUCCESS_DURATION;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.SLOW_CALLS_TO_OPEN;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.SLOW_SUCCESS_DURATION;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.globalPaymentsKey;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.recordFailures;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.recordSuccess;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.recordSuccesses;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class StateTransitionTest {

    @Test
    void closedToOpenByAbsoluteFailureCountThreshold() {
        // Given a CLOSED circuit with a low absolute failure threshold
        CircuitBreakerTestFixtures.TestHarness harness =
                CircuitBreakerTestFixtures.newHarness(CircuitBreakerTestFixtures.absoluteFailureConfig());
        CircuitBreaker circuitBreaker = harness.breaker(globalPaymentsKey());

        // When enough failures are recorded to reach the absolute threshold
        recordFailures(circuitBreaker, ABSOLUTE_FAILURE_THRESHOLD);

        // Then the circuit opens without waiting for minimumNumberOfCalls
        assertThat(circuitBreaker.currentState()).isEqualTo(CircuitBreakerState.OPEN);
    }

    @Test
    void closedToOpenByFailureRateAfterMinimumNumberOfCalls() {
        // Given a CLOSED circuit configured for rate-based opening
        CircuitBreakerTestFixtures.TestHarness harness =
                CircuitBreakerTestFixtures.newHarness(CircuitBreakerTestFixtures.failureRateConfig());
        CircuitBreaker circuitBreaker = harness.breaker(globalPaymentsKey());

        // When minimum calls are reached and the failure rate exceeds the threshold
        recordFailures(circuitBreaker, MINIMUM_NUMBER_OF_CALLS);

        // Then the circuit opens due to failure rate
        assertThat(circuitBreaker.currentState()).isEqualTo(CircuitBreakerState.OPEN);
    }

    @Test
    void closedToOpenBySlowCallRateAfterMinimumNumberOfCalls() {
        // Given a CLOSED circuit configured for slow-call rate opening
        CircuitBreakerTestFixtures.TestHarness harness =
                CircuitBreakerTestFixtures.newHarness(CircuitBreakerTestFixtures.slowCallRateConfig());
        CircuitBreaker circuitBreaker = harness.breaker(globalPaymentsKey());

        // When slow and fast successful calls reach minimumNumberOfCalls with slow rate above threshold
        for (int i = 0; i < SLOW_CALLS_TO_OPEN; i++) {
            recordSuccess(circuitBreaker, SLOW_SUCCESS_DURATION);
        }
        assertThat(circuitBreaker.currentState()).isEqualTo(CircuitBreakerState.CLOSED);

        recordSuccess(circuitBreaker, FAST_SUCCESS_DURATION);

        // Then the circuit opens due to slow-call rate (2 of 3 calls slow = 67%)
        assertThat(circuitBreaker.currentState()).isEqualTo(CircuitBreakerState.OPEN);
    }

    @Test
    void openToHalfOpenAfterOpenUntil() {
        // Given an OPEN circuit with a known open-state duration
        CircuitBreakerTestFixtures.TestHarness harness =
                CircuitBreakerTestFixtures.newHarness(CircuitBreakerTestFixtures.timedTransitionConfig());
        CircuitBreaker circuitBreaker = harness.breaker(globalPaymentsKey());
        recordFailures(circuitBreaker, ABSOLUTE_FAILURE_THRESHOLD);
        assertThat(circuitBreaker.currentState()).isEqualTo(CircuitBreakerState.OPEN);

        // When the configured open duration elapses
        harness.clock().advance(OPEN_STATE_DURATION);

        // Then the circuit moves to HALF_OPEN on the next read
        assertThat(circuitBreaker.currentState()).isEqualTo(CircuitBreakerState.HALF_OPEN);
    }

    @Test
    void halfOpenToClosedAfterSuccessThreshold() {
        // Given a HALF_OPEN circuit waiting for trial successes
        CircuitBreakerTestFixtures.TestHarness harness =
                CircuitBreakerTestFixtures.newHarness(CircuitBreakerTestFixtures.timedTransitionConfig());
        CircuitBreaker circuitBreaker = harness.breaker(globalPaymentsKey());
        recordFailures(circuitBreaker, ABSOLUTE_FAILURE_THRESHOLD);
        harness.clock().advance(OPEN_STATE_DURATION);
        assertThat(circuitBreaker.currentState()).isEqualTo(CircuitBreakerState.HALF_OPEN);

        // When enough successful trial calls are recorded
        recordSuccesses(circuitBreaker, HALF_OPEN_SUCCESS_THRESHOLD);

        // Then the circuit closes
        assertThat(circuitBreaker.currentState()).isEqualTo(CircuitBreakerState.CLOSED);
    }

    @Test
    void halfOpenToOpenAfterTrialFailure() {
        // Given a HALF_OPEN circuit
        CircuitBreakerTestFixtures.TestHarness harness =
                CircuitBreakerTestFixtures.newHarness(CircuitBreakerTestFixtures.timedTransitionConfig());
        CircuitBreaker circuitBreaker = harness.breaker(globalPaymentsKey());
        recordFailures(circuitBreaker, ABSOLUTE_FAILURE_THRESHOLD);
        harness.clock().advance(OPEN_STATE_DURATION);
        assertThat(circuitBreaker.currentState()).isEqualTo(CircuitBreakerState.HALF_OPEN);

        // When a trial call fails
        circuitBreaker.tryAcquirePermission();
        circuitBreaker.recordFailure(new RuntimeException("trial failure"),
                CircuitBreakerTestFixtures.FAST_CALL_DURATION);

        // Then the circuit reopens immediately
        assertThat(circuitBreaker.currentState()).isEqualTo(CircuitBreakerState.OPEN);
    }
}
