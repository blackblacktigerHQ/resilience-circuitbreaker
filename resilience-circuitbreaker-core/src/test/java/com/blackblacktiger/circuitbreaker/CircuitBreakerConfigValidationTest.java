package com.blackblacktiger.circuitbreaker;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.window.SlidingWindowType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.ABSOLUTE_FAILURE_THRESHOLD;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.HALF_OPEN_MAX_CALLS;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.HALF_OPEN_SUCCESS_THRESHOLD;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.MINIMUM_NUMBER_OF_CALLS;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("contract")
class CircuitBreakerConfigValidationTest {

    @Test
    void rejectsZeroFailureCountThreshold() {
        assertThatThrownBy(() -> CircuitBreakerConfig.builder()
                .failureCountThreshold(0)
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("failureCountThreshold");
    }

    @Test
    void rejectsZeroMinimumNumberOfCalls() {
        assertThatThrownBy(() -> CircuitBreakerConfig.builder()
                .minimumNumberOfCalls(0)
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("minimumNumberOfCalls");
    }

    @Test
    void rejectsZeroCountBasedWindowSize() {
        assertThatThrownBy(() -> CircuitBreakerConfig.builder()
                .slidingWindowType(SlidingWindowType.COUNT_BASED)
                .slidingWindowSizeInCalls(0)
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("slidingWindowSizeInCalls");
    }

    @Test
    void rejectsZeroTimeBasedWindowDuration() {
        assertThatThrownBy(() -> CircuitBreakerConfig.builder()
                .slidingWindowType(SlidingWindowType.TIME_BASED)
                .slidingWindowDurationInSecs(0)
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("slidingWindowDurationInSecs");
    }

    @Test
    void rejectsHalfOpenSuccessThresholdGreaterThanMaxCalls() {
        assertThatThrownBy(() -> CircuitBreakerConfig.builder()
                .halfOpenMaxCallsCount(HALF_OPEN_MAX_CALLS)
                .halfOpenSuccessThresholdCount(HALF_OPEN_MAX_CALLS + 1)
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("halfOpenSuccessThresholdCount");
    }

    @ParameterizedTest
    @MethodSource("invalidRatePercentages")
    void rejectsInvalidRatePercentages(int invalidRate) {
        assertThatThrownBy(() -> CircuitBreakerConfig.builder()
                .failureRateThresholdPercentage(invalidRate)
                .minimumNumberOfCalls(MINIMUM_NUMBER_OF_CALLS)
                .failureCountThreshold(ABSOLUTE_FAILURE_THRESHOLD)
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("failureRateThresholdPercentage");
    }

    private static Stream<Arguments> invalidRatePercentages() {
        return Stream.of(Arguments.of(-1), Arguments.of(101));
    }
}
