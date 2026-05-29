package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.redis.RedisCircuitBreakerStateStore;
import com.blackblacktiger.circuitbreaker.store.CircuitBreakerStateStore;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

/**
 * Redis-backed state store wiring when {@code resilience.circuitbreaker.store-type=redis}.
 */
@AutoConfiguration(after = CircuitBreakerAutoConfiguration.class)
@ConditionalOnClass({RedisCircuitBreakerStateStore.class, RedisClient.class})
@ConditionalOnProperty(prefix = "resilience.circuitbreaker", name = "store-type", havingValue = "redis")
public class RedisCircuitBreakerAutoConfiguration {

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnMissingBean(name = "circuitBreakerRedisClient")
    public RedisClient circuitBreakerRedisClient(CircuitBreakerProperties properties) {
        return RedisClient.create(CircuitBreakerRedisUriResolver.resolve(properties.getRedis()));
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnMissingBean(name = "circuitBreakerRedisConnection")
    public StatefulRedisConnection<String, String> circuitBreakerRedisConnection(RedisClient circuitBreakerRedisClient) {
        return circuitBreakerRedisClient.connect();
    }

    @Bean
    @ConditionalOnMissingBean(CircuitBreakerStateStore.class)
    public CircuitBreakerStateStore circuitBreakerStateStore(
            StatefulRedisConnection<String, String> circuitBreakerRedisConnection) {
        return new RedisCircuitBreakerStateStore(circuitBreakerRedisConnection);
    }
}
