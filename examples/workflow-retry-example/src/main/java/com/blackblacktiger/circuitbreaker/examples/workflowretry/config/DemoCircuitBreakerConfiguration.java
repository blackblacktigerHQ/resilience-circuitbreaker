package com.blackblacktiger.circuitbreaker.examples.workflowretry.config;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.config.InMemoryCircuitBreakerConfigRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class DemoCircuitBreakerConfiguration {

    private static final int DEMO_FAILURE_COUNT_THRESHOLD = 3;
    private static final int DEMO_MINIMUM_NUMBER_OF_CALLS = 3;
    private static final int DEMO_OPEN_STATE_DURATION_IN_SECS = 15;
    private static final int DEMO_HALF_OPEN_MAX_CALLS = 2;
    private static final int DEMO_HALF_OPEN_SUCCESS_THRESHOLD = 2;

    @Bean
    ApplicationRunner fastDemoThresholds(CircuitBreakerConfigRepository configRepository) {
        return args -> {
            if (!(configRepository instanceof InMemoryCircuitBreakerConfigRepository inMemory)) {
                return;
            }
            inMemory.registerTypeOverride(WorkflowResourceKeys.TYPE, CircuitBreakerConfig.builder()
                    .failureCountThreshold(DEMO_FAILURE_COUNT_THRESHOLD)
                    .minimumNumberOfCalls(DEMO_MINIMUM_NUMBER_OF_CALLS)
                    .openStateDurationInSecs(DEMO_OPEN_STATE_DURATION_IN_SECS)
                    .halfOpenMaxCallsCount(DEMO_HALF_OPEN_MAX_CALLS)
                    .halfOpenSuccessThresholdCount(DEMO_HALF_OPEN_SUCCESS_THRESHOLD)
                    .build());
        };
    }
}
