package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("spring")
@Tag("integration")
class CircuitProtectedAspectSpringIT {

    private static final int FAILURE_COUNT_THRESHOLD = 3;

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    CircuitBreakerAutoConfiguration.class,
                    AopAutoConfiguration.class))
            .withUserConfiguration(ProtectedServiceConfiguration.class)
            .withPropertyValues(
                    "resilience.circuitbreaker.defaults.failure-count-threshold=" + FAILURE_COUNT_THRESHOLD,
                    "resilience.circuitbreaker.defaults.minimum-number-of-calls=100",
                    "resilience.circuitbreaker.metrics.enabled=false");

    @Test
    void circuitProtectedAspectOpensCircuitAndInvokesFallbackForDynamicResourceKey() {
        contextRunner.run(context -> {
            ProtectedPaymentService service = context.getBean(ProtectedPaymentService.class);
            CircuitBreakerRegistry registry = context.getBean(CircuitBreakerRegistry.class);

            // Given a proxied bean whose resource key is resolved from method arguments
            assertThat(AopUtils.isAopProxy(service)).isTrue();
            ResourceKey resourceKey = ResourceKey.of("tenant-a", ResourceType.EXTERNAL_API, "order-42");

            // When repeated failures occur through the aspect for the same dynamic key
            assertThatThrownBy(() -> service.charge("tenant-a", "order-42"))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessage("payment failed");
            assertThatThrownBy(() -> service.charge("tenant-a", "order-42"))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessage("payment failed");
            assertThat(service.charge("tenant-a", "order-42"))
                    .isEqualTo("fallback:tenant-a:order-42");

            // Then the circuit is OPEN for that tenant + resourceId
            assertThat(registry.get(resourceKey).currentState()).isEqualTo(CircuitBreakerState.OPEN);
            assertThat(service.getInvocationCount()).isEqualTo(FAILURE_COUNT_THRESHOLD);

            // And a subsequent LIVE call is blocked and routed to the fallback
            assertThat(service.charge("tenant-a", "order-42"))
                    .isEqualTo("fallback:tenant-a:order-42");
            assertThat(service.getInvocationCount()).isEqualTo(FAILURE_COUNT_THRESHOLD);

            // And a different dynamic key remains isolated
            ResourceKey otherKey = ResourceKey.of("tenant-a", ResourceType.EXTERNAL_API, "order-99");
            assertThat(registry.get(otherKey).currentState()).isEqualTo(CircuitBreakerState.CLOSED);
            assertThatThrownBy(() -> service.charge("tenant-a", "order-99"))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessage("payment failed");
            assertThat(service.getInvocationCount()).isEqualTo(FAILURE_COUNT_THRESHOLD + 1);
        });
    }

    static class ProtectedPaymentService {

        private final AtomicInteger invocationCount = new AtomicInteger();

        @CircuitProtected(
                resourceType = ResourceType.EXTERNAL_API,
                resourceId = "#orderId",
                tenantId = "#tenantId",
                fallbackMethod = "chargeFallback")
        public String charge(String tenantId, String orderId) {
            invocationCount.incrementAndGet();
            throw new RuntimeException("payment failed");
        }

        String chargeFallback(String tenantId, String orderId, Throwable cause) {
            return "fallback:" + tenantId + ":" + orderId;
        }

        int getInvocationCount() {
            return invocationCount.get();
        }
    }

    @Configuration
    static class ProtectedServiceConfiguration {

        @Bean
        ProtectedPaymentService protectedPaymentService() {
            return new ProtectedPaymentService();
        }
    }
}
