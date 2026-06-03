package com.blackblacktiger.circuitbreaker.spring.actuator;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEvent;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventType;
import com.blackblacktiger.circuitbreaker.event.NoOpCircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MicrometerCircuitBreakerEventPublisherTest {

    private static final ResourceKey RESOURCE_KEY =
            ResourceKey.of("acme", ResourceType.EXTERNAL_API, "payments.charge");

    private SimpleMeterRegistry meterRegistry;
    private MicrometerCircuitBreakerEventPublisher publisher;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        publisher = new MicrometerCircuitBreakerEventPublisher(
                NoOpCircuitBreakerEventPublisher.INSTANCE, meterRegistry);
    }

    @Test
    void publishesBlockedCallCounterWithTags() {
        publisher.publish(event(CircuitBreakerEventType.CALL_BLOCKED, CircuitBreakerState.OPEN));

        Counter counter = meterRegistry.find("circuitbreaker.calls.blocked")
                .tag("tenantId", "acme")
                .tag("resourceType", "EXTERNAL_API")
                .tag("resourceId", "payments.charge")
                .tag("state", "OPEN")
                .tag("mode", "LIVE")
                .counter();

        assertThat(counter).isNotNull();
        assertThat(counter.count()).isEqualTo(1.0);
    }

    @Test
    void publishesStateChangedCounterWithNewStateTag() {
        CircuitBreakerEvent event = CircuitBreakerEvent.builder(CircuitBreakerEventType.STATE_CHANGED, RESOURCE_KEY)
                .oldState(CircuitBreakerState.CLOSED)
                .newState(CircuitBreakerState.OPEN)
                .mode(CircuitBreakerMode.LIVE)
                .build();

        publisher.publish(event);

        Counter counter = meterRegistry.find("circuitbreaker.state.changed")
                .tag("state", "OPEN")
                .counter();

        assertThat(counter).isNotNull();
        assertThat(counter.count()).isEqualTo(1.0);
    }

    @Test
    void publishesDryRunWouldBlockCounter() {
        publisher.publish(event(CircuitBreakerEventType.DRY_RUN_WOULD_BLOCK, CircuitBreakerState.OPEN));

        assertThat(meterRegistry.find("circuitbreaker.dryrun.would_block").counter()).isNotNull();
    }

    private static CircuitBreakerEvent event(CircuitBreakerEventType type, CircuitBreakerState state) {
        return CircuitBreakerEvent.builder(type, RESOURCE_KEY)
                .newState(state)
                .mode(CircuitBreakerMode.LIVE)
                .build();
    }
}
