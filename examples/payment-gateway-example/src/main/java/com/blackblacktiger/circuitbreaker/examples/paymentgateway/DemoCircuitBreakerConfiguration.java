package com.blackblacktiger.circuitbreaker.examples.paymentgateway;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.config.InMemoryCircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class DemoCircuitBreakerConfiguration {

    @Bean
    ApplicationRunner fastDemoThresholds(CircuitBreakerConfigRepository configRepository) {
        return args -> {
            if (!(configRepository instanceof InMemoryCircuitBreakerConfigRepository inMemory)) {
                return;
            }
            inMemory.registerTypeOverride(ResourceType.EXTERNAL_API, CircuitBreakerConfig.builder()
                    .failureCountThreshold(3)
                    .minimumNumberOfCalls(3)
                    .openStateDurationInSecs(30)
                    .slowCallThresholdInSecs(1)
                    .slowCallRateThresholdPercentage(50)
                    .build());
        };
    }
}
