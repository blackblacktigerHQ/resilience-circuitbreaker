package com.blackblacktiger.circuitbreaker.spring;

import io.lettuce.core.RedisURI;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.util.StringUtils;

/**
 * Resolves Lettuce {@link RedisURI} from structured fields or an optional URL override.
 */
final class CircuitBreakerRedisUriResolver {

    private CircuitBreakerRedisUriResolver() {
    }

    static RedisURI resolve(CircuitBreakerProperties.Redis redis) {
        if (StringUtils.hasText(redis.getUrl())) {
            return RedisURI.create(redis.getUrl().trim());
        }
        RedisURI.Builder builder = RedisURI.builder()
                .withHost(redis.getHost())
                .withPort(redis.getPort())
                .withDatabase(redis.getDatabase())
                .withSsl(redis.isSsl());
        if (StringUtils.hasText(redis.getUsername())) {
            char[] password = StringUtils.hasText(redis.getPassword())
                    ? redis.getPassword().toCharArray()
                    : new char[0];
            builder.withAuthentication(redis.getUsername().trim(), password);
        } else if (StringUtils.hasText(redis.getPassword())) {
            builder.withPassword(redis.getPassword().toCharArray());
        }
        return builder.build();
    }
}
