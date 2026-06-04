package com.blackblacktiger.circuitbreaker.examples.webhookdelivery.config;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.config.InMemoryCircuitBreakerConfigRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class CircuitBreakerDemoConfiguration {

    private static final int DEMO_FAILURE_COUNT_THRESHOLD = 3;
    private static final int DEMO_MINIMUM_NUMBER_OF_CALLS = 3;
    private static final int DEMO_OPEN_STATE_DURATION_IN_SECS = 30;

    @Bean
    ApplicationRunner fastDemoThresholds(CircuitBreakerConfigRepository configRepository) {
        return args -> {
            if (!(configRepository instanceof InMemoryCircuitBreakerConfigRepository inMemory)) {
                return;
            }
            inMemory.registerTypeOverride(WebhookResourceKeys.TYPE, CircuitBreakerConfig.builder()
                    .failureCountThreshold(DEMO_FAILURE_COUNT_THRESHOLD)
                    .minimumNumberOfCalls(DEMO_MINIMUM_NUMBER_OF_CALLS)
                    .openStateDurationInSecs(DEMO_OPEN_STATE_DURATION_IN_SECS)
                    .build());
        };
    }
}
