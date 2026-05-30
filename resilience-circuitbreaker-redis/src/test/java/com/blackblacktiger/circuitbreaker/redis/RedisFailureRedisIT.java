package com.blackblacktiger.circuitbreaker.redis;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.support.TestClock;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisConnectionException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.blackblacktiger.circuitbreaker.support.CircuitBreakerTestFixtures.INITIAL_INSTANT;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("redis")
@Tag("integration")
class RedisFailureRedisIT {

    private static final int UNAVAILABLE_REDIS_PORT = 6399;

    @Test
    void redisUnavailableFailsWhenConnecting() {
        // Given a Redis client pointing at an unavailable endpoint
        RedisClient redisClient = RedisClient.create("redis://127.0.0.1:" + UNAVAILABLE_REDIS_PORT);
        ResourceKey resourceKey = ResourceKey.global(ResourceType.EXTERNAL_API, "redis.unavailable");

        // When state is accessed through the store
        // Then connection fails before the protected business path can proceed
        assertThatThrownBy(() -> {
            try (var connection = redisClient.connect()) {
                RedisCircuitBreakerStateStore store =
                        new RedisCircuitBreakerStateStore(connection, new TestClock(INITIAL_INSTANT));
                store.get(resourceKey);
            } finally {
                redisClient.shutdown();
            }
        }).isInstanceOf(RedisConnectionException.class);
    }
}
