package com.blackblacktiger.circuitbreaker;

import com.blackblacktiger.circuitbreaker.core.CircuitBreaker;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.ABSOLUTE_FAILURE_THRESHOLD;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.TENANT_ACME;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.TENANT_GLOBEX;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.globalPaymentsKey;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.recordFailures;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.tenantPaymentsKey;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class RegistryIsolationTest {

    @Test
    void sameResourceKeySharesState() {
        // Given two breaker handles for the same resource key
        CircuitBreakerTestFixtures.TestHarness harness =
                CircuitBreakerTestFixtures.newHarness(CircuitBreakerTestFixtures.absoluteFailureConfig());
        ResourceKey resourceKey = globalPaymentsKey();
        CircuitBreaker first = harness.registry().get(resourceKey);
        CircuitBreaker second = harness.registry().get(resourceKey);

        // When one handle opens the circuit
        recordFailures(first, ABSOLUTE_FAILURE_THRESHOLD);

        // Then the other handle observes the same OPEN state
        assertThat(second.currentState()).isEqualTo(CircuitBreakerState.OPEN);
        assertThat(first).isSameAs(second);
    }

    @Test
    void differentTenantIdIsolatesState() {
        // Given two resource keys that differ only by tenant
        CircuitBreakerTestFixtures.TestHarness harness =
                CircuitBreakerTestFixtures.newHarness(CircuitBreakerTestFixtures.absoluteFailureConfig());
        CircuitBreaker tenantA = harness.breaker(tenantPaymentsKey(TENANT_ACME));
        CircuitBreaker tenantB = harness.breaker(tenantPaymentsKey(TENANT_GLOBEX));

        // When tenant A opens its circuit
        recordFailures(tenantA, ABSOLUTE_FAILURE_THRESHOLD);

        // Then tenant B remains CLOSED
        assertThat(tenantA.currentState()).isEqualTo(CircuitBreakerState.OPEN);
        assertThat(tenantB.currentState()).isEqualTo(CircuitBreakerState.CLOSED);
    }
}
