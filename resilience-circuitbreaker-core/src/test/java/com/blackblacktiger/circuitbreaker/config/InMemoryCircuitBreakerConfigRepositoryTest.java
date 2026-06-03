package com.blackblacktiger.circuitbreaker.config;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryCircuitBreakerConfigRepositoryTest {

    private static final ResourceKey SLACK_KEY =
            ResourceKey.global(ResourceType.EXTERNAL_API, "slack.sendMessage");

    @Test
    void getConfigUsesExactResourceKeyOverrideFirst() {
        CircuitBreakerConfig global = CircuitBreakerConfig.builder()
                .failureCountThreshold(10)
                .build();
        CircuitBreakerConfig exact = CircuitBreakerConfig.builder()
                .failureCountThreshold(2)
                .build();

        InMemoryCircuitBreakerConfigRepository repository =
                new InMemoryCircuitBreakerConfigRepository(global);
        repository.registerOverride(SLACK_KEY, exact);

        assertThat(repository.getConfig(SLACK_KEY).failureCountThreshold()).isEqualTo(2);
    }

    @Test
    void getConfigFallsBackToResourceTypeOverride() {
        CircuitBreakerConfig global = CircuitBreakerConfig.builder()
                .failureCountThreshold(10)
                .build();
        CircuitBreakerConfig typeOverride = CircuitBreakerConfig.builder()
                .mode(CircuitBreakerMode.DRY_RUN)
                .build();

        InMemoryCircuitBreakerConfigRepository repository =
                new InMemoryCircuitBreakerConfigRepository(global);
        repository.registerTypeOverride(ResourceType.EXTERNAL_API, typeOverride);

        CircuitBreakerConfig resolved = repository.getConfig(SLACK_KEY);

        assertThat(resolved.mode()).isEqualTo(CircuitBreakerMode.DRY_RUN);
        assertThat(resolved.resourceKey()).isEqualTo(SLACK_KEY);
    }

    @Test
    void getConfigUsesGlobalDefaultWhenNoOverrideMatches() {
        CircuitBreakerConfig global = CircuitBreakerConfig.builder()
                .minimumNumberOfCalls(25)
                .build();

        InMemoryCircuitBreakerConfigRepository repository =
                new InMemoryCircuitBreakerConfigRepository(global);

        CircuitBreakerConfig resolved = repository.getConfig(SLACK_KEY);

        assertThat(resolved.minimumNumberOfCalls()).isEqualTo(25);
        assertThat(resolved.resourceKey()).isEqualTo(SLACK_KEY);
    }

    @Test
    void typeOverrideDoesNotInheritUnsetFieldsFromGlobalDefault() {
        CircuitBreakerConfig global = CircuitBreakerConfig.builder()
                .failureCountThreshold(10)
                .minimumNumberOfCalls(25)
                .build();
        CircuitBreakerConfig typeOverride = CircuitBreakerConfig.builder()
                .failureCountThreshold(3)
                .build();

        InMemoryCircuitBreakerConfigRepository repository =
                new InMemoryCircuitBreakerConfigRepository(global);
        repository.registerTypeOverride(ResourceType.EXTERNAL_API, typeOverride);

        CircuitBreakerConfig resolved = repository.getConfig(SLACK_KEY);

        assertThat(resolved.failureCountThreshold()).isEqualTo(3);
        assertThat(resolved.minimumNumberOfCalls())
                .isEqualTo(CircuitBreakerConfig.DEFAULT_MINIMUM_NUMBER_OF_CALLS);
    }
}
