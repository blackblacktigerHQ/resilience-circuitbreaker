package com.blackblacktiger.circuitbreaker.redis;

import com.blackblacktiger.circuitbreaker.config.CircuitBreakerConfig;
import com.blackblacktiger.circuitbreaker.exception.CircuitBreakerStoreException;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.store.CircuitBreakerStateSnapshot;
import com.blackblacktiger.circuitbreaker.store.CircuitBreakerStateStore;
import com.blackblacktiger.circuitbreaker.store.HalfOpenTrialResult;
import com.blackblacktiger.circuitbreaker.store.StateStoreSupport;
import com.blackblacktiger.circuitbreaker.time.ClockProvider;
import io.lettuce.core.RedisException;
import io.lettuce.core.TransactionResult;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;

import java.time.Duration;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Redis-backed distributed circuit breaker state store using Lettuce with optimistic locking.
 */
public final class RedisCircuitBreakerStateStore implements CircuitBreakerStateStore {

    private static final int MAX_UPDATE_RETRIES = 5;

    private final StatefulRedisConnection<String, String> connection;
    private final ClockProvider clockProvider;
    private final RedisSnapshotCodec codec = new RedisSnapshotCodec();

    public RedisCircuitBreakerStateStore(StatefulRedisConnection<String, String> connection) {
        this(connection, ClockProvider.systemUtc());
    }

    public RedisCircuitBreakerStateStore(
            StatefulRedisConnection<String, String> connection,
            ClockProvider clockProvider) {
        this.connection = connection;
        this.clockProvider = clockProvider;
    }

    @Override
    public CircuitBreakerStateSnapshot get(ResourceKey resourceKey) {
        String redisKey = RedisCircuitBreakerKeys.stateKey(resourceKey);
        try {
            RedisCommands<String, String> commands = connection.sync();
            Map<String, String> currentHash = commands.hgetall(redisKey);
            CircuitBreakerStateSnapshot current = codec.fromHash(currentHash);
            CircuitBreakerStateSnapshot updated =
                    StateStoreSupport.loadSnapshot(current, resourceKey, clockProvider);
            if (current != null && updated.equals(current)) {
                return updated;
            }
            if (current != null && !updated.equals(current)) {
                return execute(resourceKey, ignored -> updated);
            }
            return updated;
        } catch (RedisException ex) {
            throw new CircuitBreakerStoreException(resourceKey, "Redis read failed for key " + redisKey, ex);
        }
    }

    @Override
    public CircuitBreakerStateSnapshot updateAfterSuccess(
            ResourceKey resourceKey,
            CircuitBreakerConfig config,
            Duration duration) {
        return execute(resourceKey, snapshot ->
                StateStoreSupport.applySuccessUpdate(snapshot, config, duration, clockProvider));
    }

    @Override
    public CircuitBreakerStateSnapshot updateAfterFailure(
            ResourceKey resourceKey,
            CircuitBreakerConfig config,
            Throwable throwable,
            Duration duration) {
        if (!StateStoreSupport.countsAsFailure(throwable, config)) {
            return get(resourceKey);
        }
        return execute(resourceKey, snapshot ->
                StateStoreSupport.applyFailureUpdate(snapshot, config, duration, clockProvider));
    }

    @Override
    public CircuitBreakerStateSnapshot acquireHalfOpenTrial(ResourceKey resourceKey, CircuitBreakerConfig config) {
        return tryAcquireHalfOpenTrial(resourceKey, config).snapshot();
    }

    @Override
    public HalfOpenTrialResult tryAcquireHalfOpenTrial(ResourceKey resourceKey, CircuitBreakerConfig config) {
        HalfOpenTrialResult[] holder = new HalfOpenTrialResult[1];
        execute(resourceKey, snapshot -> {
            HalfOpenTrialResult trial = StateStoreSupport.tryAcquireHalfOpenTrial(snapshot, config);
            holder[0] = trial;
            return trial.granted() ? trial.snapshot() : snapshot;
        });
        return holder[0] != null ? holder[0] : new HalfOpenTrialResult(false, get(resourceKey));
    }

    private CircuitBreakerStateSnapshot execute(ResourceKey resourceKey, UnaryOperator<CircuitBreakerStateSnapshot> updater) {
        String redisKey = RedisCircuitBreakerKeys.stateKey(resourceKey);
        for (int attempt = 0; attempt < MAX_UPDATE_RETRIES; attempt++) {
            try {
                RedisCommands<String, String> commands = connection.sync();
                commands.watch(redisKey);
                Map<String, String> currentHash = commands.hgetall(redisKey);
                CircuitBreakerStateSnapshot current = codec.fromHash(currentHash);
                CircuitBreakerStateSnapshot loaded =
                        StateStoreSupport.loadSnapshot(current, resourceKey, clockProvider);
                CircuitBreakerStateSnapshot updated = updater.apply(loaded);
                commands.multi();
                persist(commands, redisKey, updated);
                TransactionResult execResult = commands.exec();
                if (execResult != null && !execResult.wasDiscarded()) {
                    return updated;
                }
            } catch (RedisException ex) {
                throw new CircuitBreakerStoreException(resourceKey, "Redis update failed for key " + redisKey, ex);
            }
        }
        throw new CircuitBreakerStoreException(
                resourceKey,
                "Redis update exhausted retries for key " + redisKey,
                null);
    }

    private void persist(RedisCommands<String, String> commands, String redisKey, CircuitBreakerStateSnapshot snapshot) {
        Map<String, String> hash = codec.toHash(snapshot);
        commands.del(redisKey);
        commands.hset(redisKey, hash);
    }
}
