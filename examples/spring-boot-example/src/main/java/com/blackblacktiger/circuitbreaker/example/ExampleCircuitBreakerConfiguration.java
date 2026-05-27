package com.blackblacktiger.circuitbreaker.example;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.config.InMemoryCircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
class ExampleCircuitBreakerConfiguration {

    @Bean
    ApplicationRunner demoCircuitBreakerSettings(CircuitBreakerConfigRepository configRepository) {
        return args -> {
            if (!(configRepository instanceof InMemoryCircuitBreakerConfigRepository inMemory)) {
                return;
            }
            CircuitBreakerConfig demoDefaults = CircuitBreakerConfig.builder()
                    .failureThreshold(3)
                    .minimumNumberOfCalls(3)
                    .openStateDuration(Duration.ofSeconds(30))
                    .build();
            inMemory.registerTypeOverride(ResourceType.EXTERNAL_API, demoDefaults);
            inMemory.registerTypeOverride(ResourceType.SDK_INVOCATION, demoDefaults);
        };
    }
}
