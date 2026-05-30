package com.blackblacktiger.circuitbreaker;

import com.blackblacktiger.circuitbreaker.core.CircuitBreaker;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventType;
import com.blackblacktiger.circuitbreaker.exception.CircuitBreakerOpenException;
import com.blackblacktiger.circuitbreaker.support.CapturingEventPublisher;
import com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.ABSOLUTE_FAILURE_THRESHOLD;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.globalPaymentsKey;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.recordFailures;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@Tag("unit")
class CircuitBreakerModeTest {

    @Test
    void openBlocksCallInLiveMode() {
        // Given an OPEN circuit in LIVE mode
        CircuitBreakerTestFixtures.TestHarness harness =
                CircuitBreakerTestFixtures.newHarness(CircuitBreakerTestFixtures.absoluteFailureConfig());
        CircuitBreaker circuitBreaker = harness.breaker(globalPaymentsKey());
        recordFailures(circuitBreaker, ABSOLUTE_FAILURE_THRESHOLD);

        // When a protected call is attempted
        // Then the call is rejected
        assertThatCode(() -> circuitBreaker.execute(() -> "blocked"))
                .isInstanceOf(CircuitBreakerOpenException.class);
    }

    @Test
    void openAllowsCallInDryRunMode() {
        // Given an OPEN circuit in DRY_RUN mode
        CircuitBreakerTestFixtures.TestHarness harness =
                CircuitBreakerTestFixtures.newHarness(CircuitBreakerTestFixtures.dryRunConfig());
        CircuitBreaker circuitBreaker = harness.breaker(globalPaymentsKey());
        recordFailures(circuitBreaker, ABSOLUTE_FAILURE_THRESHOLD);

        // When a protected call is attempted
        String result = circuitBreaker.execute(() -> "allowed");

        // Then the business call proceeds
        assertThat(result).isEqualTo("allowed");
    }

    @Test
    void dryRunEmitsWouldBlockEvent() {
        // Given an OPEN circuit in DRY_RUN mode
        CapturingEventPublisher events = new CapturingEventPublisher();
        CircuitBreakerTestFixtures.TestHarness harness =
                CircuitBreakerTestFixtures.newHarness(CircuitBreakerTestFixtures.dryRunConfig(), events);
        CircuitBreaker circuitBreaker = harness.breaker(globalPaymentsKey());
        recordFailures(circuitBreaker, ABSOLUTE_FAILURE_THRESHOLD);

        // When permission is checked
        circuitBreaker.tryAcquirePermission();

        // Then a DRY_RUN_WOULD_BLOCK event is emitted instead of CALL_BLOCKED
        assertThat(events.eventsOfType(CircuitBreakerEventType.DRY_RUN_WOULD_BLOCK)).hasSize(1);
        assertThat(events.eventsOfType(CircuitBreakerEventType.CALL_BLOCKED)).isEmpty();
    }
}
