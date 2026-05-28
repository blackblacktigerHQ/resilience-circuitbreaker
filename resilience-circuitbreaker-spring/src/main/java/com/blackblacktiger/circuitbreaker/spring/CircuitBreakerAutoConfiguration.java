package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.config.InMemoryCircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.core.DefaultCircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.event.LoggingCircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.resource.ResourceKeyResolver;
import com.blackblacktiger.circuitbreaker.spring.actuator.MicrometerCircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.store.CircuitBreakerStateStore;
import com.blackblacktiger.circuitbreaker.store.InMemoryCircuitBreakerStateStore;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Spring Boot auto-configuration for in-memory circuit breaker usage.
 */
@AutoConfiguration
@EnableConfigurationProperties(CircuitBreakerProperties.class)
@ConditionalOnProperty(
        prefix = "resilience.circuitbreaker",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true)
public class CircuitBreakerAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public CircuitBreakerConfigRepository circuitBreakerConfigRepository(CircuitBreakerProperties properties) {
        return new InMemoryCircuitBreakerConfigRepository(properties.toGlobalDefaultConfig());
    }

    @Bean
    @ConditionalOnMissingBean(CircuitBreakerStateStore.class)
    @ConditionalOnProperty(
            prefix = "resilience.circuitbreaker",
            name = "store-type",
            havingValue = "memory",
            matchIfMissing = true)
    public CircuitBreakerStateStore inMemoryCircuitBreakerStateStore() {
        return new InMemoryCircuitBreakerStateStore();
    }

    @Bean
    @ConditionalOnMissingBean
    public CircuitBreakerEventPublisher circuitBreakerEventPublisher(
            ObjectProvider<MeterRegistry> meterRegistryProvider,
            CircuitBreakerProperties properties) {
        CircuitBreakerEventPublisher loggingPublisher = new LoggingCircuitBreakerEventPublisher();
        if (!properties.getMetrics().isEnabled()) {
            return loggingPublisher;
        }
        MeterRegistry meterRegistry = meterRegistryProvider.getIfAvailable();
        if (meterRegistry == null) {
            return loggingPublisher;
        }
        return new MicrometerCircuitBreakerEventPublisher(loggingPublisher, meterRegistry);
    }

    @Bean
    @ConditionalOnMissingBean
    public CircuitBreakerRegistry circuitBreakerRegistry(
            CircuitBreakerConfigRepository configRepository,
            CircuitBreakerStateStore stateStore,
            CircuitBreakerEventPublisher eventPublisher) {
        return new DefaultCircuitBreakerRegistry(configRepository, stateStore, eventPublisher);
    }

    @Bean
    @ConditionalOnMissingBean
    public ResourceKeyResolver resourceKeyResolver() {
        return new SpringExpressionResourceKeyResolver();
    }

    @Bean
    @ConditionalOnMissingBean
    public CircuitProtectedAspect circuitProtectedAspect(
            CircuitBreakerRegistry registry,
            CircuitBreakerConfigRepository configRepository,
            ResourceKeyResolver resourceKeyResolver) {
        return new CircuitProtectedAspect(registry, configRepository, resourceKeyResolver);
    }
}
