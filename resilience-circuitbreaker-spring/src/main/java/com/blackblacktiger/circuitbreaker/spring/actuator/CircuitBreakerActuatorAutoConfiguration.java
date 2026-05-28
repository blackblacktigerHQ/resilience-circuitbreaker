package com.blackblacktiger.circuitbreaker.spring.actuator;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.boot.actuate.autoconfigure.health.ConditionalOnEnabledHealthIndicator;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import com.blackblacktiger.circuitbreaker.spring.CircuitBreakerAutoConfiguration;

/**
 * Actuator health and Micrometer metrics for circuit breakers.
 */
@AutoConfiguration(after = CircuitBreakerAutoConfiguration.class)
@ConditionalOnClass(HealthIndicator.class)
@ConditionalOnBean(CircuitBreakerRegistry.class)
public class CircuitBreakerActuatorAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "circuitBreakerHealthIndicator")
    @ConditionalOnEnabledHealthIndicator("circuitBreaker")
    @ConditionalOnProperty(
            prefix = "resilience.circuitbreaker.health",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true)
    public HealthIndicator circuitBreakerHealthIndicator(CircuitBreakerRegistry registry) {
        return new CircuitBreakerHealthIndicator(registry);
    }

    @Bean
    @ConditionalOnClass(MeterRegistry.class)
    @ConditionalOnBean(MeterRegistry.class)
    @ConditionalOnMissingBean(CircuitBreakerMetricsBinder.class)
    @ConditionalOnProperty(
            prefix = "resilience.circuitbreaker.metrics",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true)
    public MeterBinder circuitBreakerMetricsBinder(CircuitBreakerRegistry registry) {
        return new CircuitBreakerMetricsBinder(registry);
    }
}
