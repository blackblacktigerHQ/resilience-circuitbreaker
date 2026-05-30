package com.blackblacktiger.circuitbreaker.redis;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.config.InMemoryCircuitBreakerConfigRepository;
import com.blackblacktiger.circuitbreaker.core.CircuitBreaker;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.core.DefaultCircuitBreakerRegistry;
import com.blackblacktiger.circuitbreaker.event.NoOpCircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.exception.CircuitBreakerStoreException;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures;
import com.blackblacktiger.circuitbreaker.support.TestClock;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.ABSOLUTE_FAILURE_THRESHOLD;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.INITIAL_INSTANT;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.TENANT_ACME;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.TENANT_GLOBEX;
import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.recordFailures;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("redis")
@Tag("integration")
class RedisSharedStateRedisIT {

    private static RedisClient redisClient;
    private static StatefulRedisConnection<String, String> connection;
    private static TestClock clock;
    private static CircuitBreakerConfig config;
    private static InMemoryCircuitBreakerConfigRepository configRepository;
    private static RedisCircuitBreakerStateStore stateStore;

    @BeforeAll
    static void setUpRedis() {
        clock = new TestClock(INITIAL_INSTANT);
        config = CircuitBreakerTestFixtures.absoluteFailureConfig();
        configRepository = new InMemoryCircuitBreakerConfigRepository(config);
        redisClient = RedisClient.create(redisUri());
        connection = redisClient.connect();
        stateStore = new RedisCircuitBreakerStateStore(connection, clock);
    }

    @AfterAll
    static void tearDownRedis() {
        if (connection != null) {
            connection.close();
        }
        if (redisClient != null) {
            redisClient.shutdown();
        }
    }

    @BeforeEach
    void cleanRedis() {
        connection.sync().flushdb();
    }

    @Test
    void openVisibleAcrossTwoRegistries() {
        // Given two registries sharing the same Redis-backed store
        ResourceKey resourceKey = ResourceKey.global(ResourceType.EXTERNAL_API, "redis.shared");
        DefaultCircuitBreakerRegistry registryA = newRegistry();
        DefaultCircuitBreakerRegistry registryB = newRegistry();
        CircuitBreaker breakerA = registryA.get(resourceKey);
        CircuitBreaker breakerB = registryB.get(resourceKey);

        // When registry A opens the circuit
        recordFailures(breakerA, ABSOLUTE_FAILURE_THRESHOLD);

        // Then registry B observes OPEN for the same resource key
        assertThat(breakerA.currentState()).isEqualTo(CircuitBreakerState.OPEN);
        assertThat(breakerB.currentState()).isEqualTo(CircuitBreakerState.OPEN);
    }

    @Test
    void differentTenantDoesNotShareState() {
        // Given two tenants using the same resource id in Redis
        ResourceKey tenantA = ResourceKey.of(TENANT_ACME, ResourceType.EXTERNAL_API, "redis.tenant");
        ResourceKey tenantB = ResourceKey.of(TENANT_GLOBEX, ResourceType.EXTERNAL_API, "redis.tenant");
        DefaultCircuitBreakerRegistry registry = newRegistry();
        CircuitBreaker breakerA = registry.get(tenantA);
        CircuitBreaker breakerB = registry.get(tenantB);

        // When tenant A opens its circuit
        recordFailures(breakerA, ABSOLUTE_FAILURE_THRESHOLD);

        // Then tenant B remains CLOSED
        assertThat(breakerA.currentState()).isEqualTo(CircuitBreakerState.OPEN);
        assertThat(breakerB.currentState()).isEqualTo(CircuitBreakerState.CLOSED);
    }

    @Test
    void redisReadFailureThrowsStoreException() {
        // Given a store backed by a live Redis instance
        ResourceKey resourceKey = ResourceKey.global(ResourceType.EXTERNAL_API, "redis.read-failure");
        stateStore.get(resourceKey);
        RedisClient isolatedClient = RedisClient.create(redisUri());
        StatefulRedisConnection<String, String> isolatedConnection = isolatedClient.connect();
        RedisCircuitBreakerStateStore isolatedStore =
                new RedisCircuitBreakerStateStore(isolatedConnection, clock);
        isolatedConnection.close();

        // When a read is attempted on a closed connection
        // Then the store wraps the Redis failure for callers
        assertThatThrownBy(() -> isolatedStore.get(resourceKey))
                .isInstanceOf(CircuitBreakerStoreException.class)
                .hasMessageContaining("Redis read failed");
        isolatedClient.shutdown();
    }

    private static String redisUri() {
        String host = System.getenv().getOrDefault("REDIS_IT_HOST", "127.0.0.1");
        String port = System.getenv().getOrDefault("REDIS_IT_PORT", "6380");
        return "redis://" + host + ":" + port;
    }

    private static DefaultCircuitBreakerRegistry newRegistry() {
        return new DefaultCircuitBreakerRegistry(
                configRepository,
                stateStore,
                NoOpCircuitBreakerEventPublisher.INSTANCE,
                clock);
    }
}
