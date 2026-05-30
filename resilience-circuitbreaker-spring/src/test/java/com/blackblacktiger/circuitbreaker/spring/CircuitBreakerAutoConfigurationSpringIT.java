package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.core.CircuitBreaker;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("spring")
class CircuitBreakerAutoConfigurationSpringIT {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(CircuitBreakerAutoConfiguration.class));

    @Test
    void conditionalOnMissingBeanPreservesUserDefinedRegistry() {
        // Given a user-defined CircuitBreakerRegistry bean
        contextRunner.withUserConfiguration(UserRegistryConfiguration.class)
                // When the auto-configuration starts
                .run(context -> {
                    // Then the user bean is used and only one registry exists
                    assertThat(context).hasSingleBean(CircuitBreakerRegistry.class);
                    assertThat(context.getBean(CircuitBreakerRegistry.class))
                            .isInstanceOf(UserCircuitBreakerRegistry.class);
                });
    }

    @Test
    void conditionalOnMissingBeanPreservesUserDefinedConfigRepository() {
        // Given a user-defined CircuitBreakerConfigRepository bean
        contextRunner.withUserConfiguration(UserConfigRepositoryConfiguration.class)
                // When the auto-configuration starts
                .run(context -> {
                    // Then the user repository is preserved
                    assertThat(context).hasSingleBean(CircuitBreakerConfigRepository.class);
                    assertThat(context.getBean(CircuitBreakerConfigRepository.class))
                            .isInstanceOf(UserCircuitBreakerConfigRepository.class);
                });
    }

    static final class UserCircuitBreakerRegistry implements CircuitBreakerRegistry {
        @Override
        public CircuitBreaker get(ResourceKey resourceKey) {
            throw new UnsupportedOperationException("test registry");
        }
    }

    static final class UserCircuitBreakerConfigRepository implements CircuitBreakerConfigRepository {
        @Override
        public CircuitBreakerConfig getConfig(ResourceKey resourceKey) {
            throw new UnsupportedOperationException("test repository");
        }
    }

    @Configuration
    static class UserRegistryConfiguration {
        @Bean
        CircuitBreakerRegistry circuitBreakerRegistry() {
            return new UserCircuitBreakerRegistry();
        }
    }

    @Configuration
    static class UserConfigRepositoryConfiguration {
        @Bean
        CircuitBreakerConfigRepository circuitBreakerConfigRepository() {
            return new UserCircuitBreakerConfigRepository();
        }
    }
}
