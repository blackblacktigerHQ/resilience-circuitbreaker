package com.blackblacktiger.circuitbreaker;

import com.blackblacktiger.circuitbreaker.core.CircuitBreaker;
import com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures;
import com.blackblacktiger.circuitbreaker.support.ThrowingEventPublisher;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.ABSOLUTE_FAILURE_THRESHOLD;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.globalPaymentsKey;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.recordFailures;
import static org.assertj.core.api.Assertions.assertThatCode;

@Tag("unit")
class EventPublishingTest {

    @Test
    void publisherFailureDoesNotBreakSuccessfulBusinessCall() {
        // Given a CLOSED circuit whose event publisher always fails
        CircuitBreakerTestFixtures.TestHarness harness = CircuitBreakerTestFixtures.newHarness(
                CircuitBreakerTestFixtures.absoluteFailureConfig(),
                new ThrowingEventPublisher());
        CircuitBreaker circuitBreaker = harness.breaker(globalPaymentsKey());

        // When the protected business call executes
        assertThatCode(() -> circuitBreaker.execute(() -> "ok")).doesNotThrowAnyException();
    }

    @Test
    void publisherFailureDoesNotBreakCallWhenOpenInDryRun() {
        // Given an OPEN DRY_RUN circuit with a throwing publisher
        CircuitBreakerTestFixtures.TestHarness harness = CircuitBreakerTestFixtures.newHarness(
                CircuitBreakerTestFixtures.dryRunConfig(),
                new ThrowingEventPublisher());
        CircuitBreaker circuitBreaker = harness.breaker(globalPaymentsKey());
        recordFailures(circuitBreaker, ABSOLUTE_FAILURE_THRESHOLD);

        // When the protected business call runs while the circuit would block in LIVE mode
        assertThatCode(() -> circuitBreaker.execute(() -> "still ok")).doesNotThrowAnyException();
    }
}
