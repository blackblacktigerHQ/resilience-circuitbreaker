package com.blackblacktiger.circuitbreaker.policy;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowMetrics;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.ABSOLUTE_FAILURE_THRESHOLD;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.FAILURE_RATE_THRESHOLD_PERCENT;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.HALF_OPEN_SUCCESS_THRESHOLD;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.INITIAL_INSTANT;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.MINIMUM_NUMBER_OF_CALLS;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.OPEN_STATE_DURATION;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class DefaultCircuitBreakerTransitionPolicyTest {

    private final DefaultCircuitBreakerTransitionPolicy policy =
            DefaultCircuitBreakerTransitionPolicy.INSTANCE;

    @Test
    void opensOnAbsoluteFailureCountBeforeMinimumNumberOfCalls() {
        // Given metrics below minimum calls but at the absolute failure threshold
        CircuitBreakerConfig config = CircuitBreakerTestFixtures.absoluteFailureConfig();
        SlidingWindowMetrics metrics = new SlidingWindowMetrics(
                ABSOLUTE_FAILURE_THRESHOLD,
                0,
                ABSOLUTE_FAILURE_THRESHOLD,
                0,
                100.0,
                0.0);
        TransitionContext context = new TransitionContext(
                CircuitBreakerState.CLOSED,
                config,
                metrics,
                0,
                0,
                INITIAL_INSTANT,
                null,
                TransitionTrigger.AFTER_CLOSED_CALL);

        // When the policy evaluates the CLOSED state
        TransitionDecision decision = policy.evaluate(context);

        // Then it opens immediately using the absolute failure reason
        assertThat(decision.shouldTransition()).isTrue();
        assertThat(decision.targetState()).isEqualTo(CircuitBreakerState.OPEN);
        assertThat(decision.reason()).isEqualTo(DefaultCircuitBreakerTransitionPolicy.REASON_FAILURE_THRESHOLD);
        assertThat(decision.resetWindow()).isFalse();
    }

    @Test
    void opensOnFailureRateOnlyAfterMinimumNumberOfCalls() {
        // Given enough calls and a failure rate above threshold
        CircuitBreakerConfig config = CircuitBreakerTestFixtures.failureRateConfig();
        int failures = (MINIMUM_NUMBER_OF_CALLS * FAILURE_RATE_THRESHOLD_PERCENT + 99) / 100;
        SlidingWindowMetrics metrics = new SlidingWindowMetrics(
                MINIMUM_NUMBER_OF_CALLS,
                MINIMUM_NUMBER_OF_CALLS - failures,
                failures,
                0,
                100.0 * failures / MINIMUM_NUMBER_OF_CALLS,
                0.0);
        TransitionContext context = new TransitionContext(
                CircuitBreakerState.CLOSED,
                config,
                metrics,
                0,
                0,
                INITIAL_INSTANT,
                null,
                TransitionTrigger.AFTER_CLOSED_CALL);

        // When the policy evaluates the CLOSED state
        TransitionDecision decision = policy.evaluate(context);

        // Then it opens due to failure rate
        assertThat(decision.shouldTransition()).isTrue();
        assertThat(decision.targetState()).isEqualTo(CircuitBreakerState.OPEN);
        assertThat(decision.reason()).isEqualTo(DefaultCircuitBreakerTransitionPolicy.REASON_FAILURE_RATE);
    }

    @Test
    void doesNotOpenOnFailureRateBeforeMinimumNumberOfCalls() {
        // Given a high failure rate but not enough total calls
        CircuitBreakerConfig config = CircuitBreakerTestFixtures.failureRateConfig();
        SlidingWindowMetrics metrics = new SlidingWindowMetrics(
                MINIMUM_NUMBER_OF_CALLS - 1,
                0,
                MINIMUM_NUMBER_OF_CALLS - 1,
                0,
                100.0,
                0.0);
        TransitionContext context = new TransitionContext(
                CircuitBreakerState.CLOSED,
                config,
                metrics,
                0,
                0,
                INITIAL_INSTANT,
                null,
                TransitionTrigger.AFTER_CLOSED_CALL);

        // When the policy evaluates the CLOSED state
        TransitionDecision decision = policy.evaluate(context);

        // Then no transition occurs because minimum calls are not met
        assertThat(decision.shouldTransition()).isFalse();
    }

    @Test
    void openToHalfOpenWhenOpenUntilReached() {
        // Given an OPEN circuit whose timeout has elapsed
        Instant openUntil = INITIAL_INSTANT;
        TransitionContext context = new TransitionContext(
                CircuitBreakerState.OPEN,
                null,
                SlidingWindowMetrics.empty(),
                0,
                0,
                INITIAL_INSTANT,
                openUntil,
                TransitionTrigger.ON_REFRESH);

        // When the policy evaluates on refresh
        TransitionDecision decision = policy.evaluate(context);

        // Then it transitions to HALF_OPEN
        assertThat(decision.shouldTransition()).isTrue();
        assertThat(decision.targetState()).isEqualTo(CircuitBreakerState.HALF_OPEN);
        assertThat(decision.reason()).isEqualTo(DefaultCircuitBreakerTransitionPolicy.REASON_OPEN_DURATION_ELAPSED);
    }

    @Test
    void halfOpenToClosedResetsWindow() {
        // Given a successful HALF_OPEN trial that meets the success threshold
        CircuitBreakerConfig config = CircuitBreakerTestFixtures.timedTransitionConfig();
        TransitionContext context = new TransitionContext(
                CircuitBreakerState.HALF_OPEN,
                config,
                SlidingWindowMetrics.empty(),
                HALF_OPEN_SUCCESS_THRESHOLD,
                HALF_OPEN_SUCCESS_THRESHOLD,
                INITIAL_INSTANT,
                INITIAL_INSTANT.plus(OPEN_STATE_DURATION),
                TransitionTrigger.AFTER_HALF_OPEN_SUCCESS);

        // When the policy evaluates after success
        TransitionDecision decision = policy.evaluate(context);

        // Then it closes and requests a window reset
        assertThat(decision.shouldTransition()).isTrue();
        assertThat(decision.targetState()).isEqualTo(CircuitBreakerState.CLOSED);
        assertThat(decision.reason())
                .isEqualTo(DefaultCircuitBreakerTransitionPolicy.REASON_HALF_OPEN_SUCCESS_THRESHOLD);
        assertThat(decision.resetWindow()).isTrue();
    }

    @Test
    void halfOpenToOpenOnTrialFailure() {
        // Given a failed HALF_OPEN trial
        CircuitBreakerConfig config = CircuitBreakerTestFixtures.timedTransitionConfig();
        TransitionContext context = new TransitionContext(
                CircuitBreakerState.HALF_OPEN,
                config,
                SlidingWindowMetrics.empty(),
                1,
                0,
                INITIAL_INSTANT,
                INITIAL_INSTANT.plus(OPEN_STATE_DURATION),
                TransitionTrigger.AFTER_HALF_OPEN_FAILURE);

        // When the policy evaluates after failure
        TransitionDecision decision = policy.evaluate(context);

        // Then it reopens immediately
        assertThat(decision.shouldTransition()).isTrue();
        assertThat(decision.targetState()).isEqualTo(CircuitBreakerState.OPEN);
        assertThat(decision.reason()).isEqualTo(DefaultCircuitBreakerTransitionPolicy.REASON_HALF_OPEN_TRIAL_FAILED);
        assertThat(decision.resetWindow()).isFalse();
    }
}
