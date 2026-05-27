package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.config.InMemoryCircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.core.DefaultCircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.event.LoggingCircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.resource.ResourceKeyResolver;
import com.blackblacktiger.circuitbreaker.store.CircuitBreakerStateStore;
import com.blackblacktiger.circuitbreaker.store.InMemoryCircuitBreakerStateStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * Default Spring wiring for in-memory circuit breaker usage.
 */
@Configuration
@EnableAspectJAutoProxy
public class CircuitBreakerAutoConfiguration {

    @Bean
    public CircuitBreakerConfigRepository circuitBreakerConfigRepository() {
        return InMemoryCircuitBreakerConfigRepository.withDefaults();
    }

    @Bean
    public CircuitBreakerStateStore circuitBreakerStateStore() {
        return new InMemoryCircuitBreakerStateStore();
    }

    @Bean
    public CircuitBreakerEventPublisher circuitBreakerEventPublisher() {
        return new LoggingCircuitBreakerEventPublisher();
    }

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry(
            CircuitBreakerConfigRepository configRepository,
            CircuitBreakerStateStore stateStore,
            CircuitBreakerEventPublisher eventPublisher) {
        return new DefaultCircuitBreakerRegistry(configRepository, stateStore, eventPublisher);
    }

    @Bean
    public ResourceKeyResolver resourceKeyResolver() {
        return new SpringExpressionResourceKeyResolver();
    }

    @Bean
    public CircuitProtectedAspect circuitProtectedAspect(
            CircuitBreakerRegistry registry,
            CircuitBreakerConfigRepository configRepository,
            ResourceKeyResolver resourceKeyResolver) {
        return new CircuitProtectedAspect(registry, configRepository, resourceKeyResolver);
    }
}
