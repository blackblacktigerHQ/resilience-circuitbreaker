# Redis-backed distributed state

Use Redis when **multiple application instances** must share one circuit per resource key. In-memory state is per JVM only — each replica would track its own failure counts and OPEN/CLOSED independently.

## When you need Redis

| Deployment | Store |
|------------|-------|
| Local dev, single pod | In-memory (`store-type: memory`) |
| Multiple replicas / pods | Redis (`store-type: redis`) |
| Custom platform | Any `CircuitBreakerStateStore` implementation |

## How it works

1. Each `ResourceKey` maps to a Redis hash key.
2. All JVMs read/write the same hash for a given key.
3. When one instance transitions a circuit to `OPEN`, the updated state is persisted in Redis.
4. Optimistic locking (Lettuce + WATCH/MULTI) handles concurrent updates.

## Why shared state?

Without Redis, each application instance maintains its own circuit state:

```text
Pod A = OPEN
Pod B = CLOSED
Pod C = CLOSED
```

That means one replica may stop sending requests to an unhealthy dependency while other replicas continue sending traffic and discovering the same failure independently.

With Redis, all replicas share circuit state for the same `ResourceKey`:

```text
Pod A ──┐
Pod B ──┼── Redis-backed circuit state
Pod C ──┘
```

When one instance transitions a circuit to `OPEN`, the updated state is persisted in Redis. Other instances observe the same state when they subsequently load or update that `ResourceKey`.

This provides consistent protection behavior across horizontally scaled deployments.

### Key format

State is stored as a Redis hash:

```
cb:{tenantId}:{resourceType}:{resourceId}:state
```

Example:

```
cb:GLOBAL:EXTERNAL_API:slack.sendMessage:state
```

Tenant-specific example:

```
cb:acme:EXTERNAL_API:payments.charge:state
```

## Example: tenant-aware isolation

Consider two tenants calling the same external dependency:

```text
acme:EXTERNAL_API:sun-direct.balance
globex:EXTERNAL_API:sun-direct.balance
```

If the dependency becomes unhealthy for tenant `acme`, the circuit for:

```text
acme:EXTERNAL_API:sun-direct.balance
```

may transition to `OPEN`.

The circuit for:

```text
globex:EXTERNAL_API:sun-direct.balance
```

remains independent and can continue processing normally.

This prevents one tenant's failing integration from becoming a noisy-neighbor problem for other tenants on the platform.

## Spring Boot setup

Add the Redis module and set `store-type`:

```xml
<dependency>
    <groupId>com.blackblacktiger</groupId>
    <artifactId>resilience-circuitbreaker-redis</artifactId>
    <version>0.1.1</version>
</dependency>
```

```yaml
resilience:
  circuitbreaker:
    store-type: redis
    redis:
      host: localhost
      port: 6379
      database: 0
      # password: secret
      # url: redis://user:secret@redis-host:6379/0   # optional full URI (TLS, ACL, cloud)
```

Connection options:

- **host / port / password / database** — typical Spring configuration
- **url** — full Lettuce URI override when you need TLS, ACL usernames, or a provider connection string

Production example:

```yaml
resilience:
  circuitbreaker:
    store-type: redis
    redis:
      host: redis.internal
      port: 6379
      password: ${REDIS_PASSWORD}
      database: 0
```

## Programmatic setup (no Spring)

```java
RedisClient redisClient = RedisClient.create("redis://localhost:6379");
StatefulRedisConnection<String, String> connection = redisClient.connect();

CircuitBreakerStateStore stateStore =
        new RedisCircuitBreakerStateStore(connection);

CircuitBreakerRegistry registry = new DefaultCircuitBreakerRegistry(
        configRepository,
        stateStore,
        eventPublisher);
```

## Example application

See [examples/redis-shared-state-example](../examples/redis-shared-state-example):

```bash
cd examples/redis-shared-state-example
docker compose up -d
mvn spring-boot:run
```

Run a second instance on another port to observe shared OPEN state — full walkthrough in the example README.

## Operations

- **Inspect state** — `HGETALL cb:GLOBAL:EXTERNAL_API:slack.sendMessage:state` (field layout is internal; prefer application APIs or actuator).
- **Do not flush production DB** — `FLUSHDB` clears all circuit state.
- **Latency** — every protected call may perform Redis reads and updates. Benchmark and size Redis connections appropriately for expected request volume.

## Redis availability

When `store-type: redis`, **Redis is on the critical path** for every protected call. The library does not fall back to in-memory state automatically.

### Startup vs runtime

| Phase | Behavior |
|-------|----------|
| **Startup** | Spring creates a Lettuce connection when the `circuitBreakerRedisConnection` bean is initialized. If Redis is unreachable, application startup fails unless you provide a custom connection bean or lazy wiring. |
| **Runtime** | Reads and updates go through `RedisCircuitBreakerStateStore`. Connection or command failures surface as `CircuitBreakerStoreException` on the calling thread. |

Treat Redis as a required dependency for Redis-backed deployments — similar to a primary database used on the request path.

### Readiness and health checks

Include Redis connectivity in **readiness** (not just liveness) when `store-type=redis`:

- Use your platform's Redis health check (Spring Data Redis, Lettuce ping, or a sidecar probe).
- The library's `circuitBreaker` actuator health indicator reports **circuit states** (OPEN/CLOSED); it does **not** verify Redis connectivity.
- Failed readiness should stop routing traffic to the instance until Redis is reachable again.

### Store failures and fail-open / fail-closed

Store errors propagate as `CircuitBreakerStoreException` (with the affected `ResourceKey` when available). The library does **not** choose fail-open vs fail-closed for you — that is application policy.

Typical options:

| Policy | When to use |
|--------|-------------|
| **Fail-closed** | Let the exception propagate (or map to 503). Safer when stale or unknown circuit state could overload a failing dependency. |
| **Fail-open** | Catch `CircuitBreakerStoreException` at a boundary and proceed without circuit protection. Use only when degraded protection is acceptable during a store outage. |

Wrap `@CircuitProtected` call sites or registry usage according to your SLO and blast-radius tolerance. Monitor `CircuitBreakerStoreException` rates alongside Redis health.

## Validation

The Redis module includes integration tests for:

- Shared `OPEN` state across registries
- Tenant isolation
- Redis connection failure handling

Run Redis integration tests with:

```bash
mvn verify -Predis -pl resilience-circuitbreaker-redis -am
```

## Current limitations

- Redis is used as a shared state store, not as a distributed lock manager.
- Redis availability and latency are part of the protected call path.
- Multi-region deployments should consider Redis replication and consistency characteristics.
- If Redis state is lost, circuit statistics rebuild from new traffic.

## Tenant isolation

Different tenants use different key prefixes (`tenantId` segment). A circuit OPEN for `acme:EXTERNAL_API:orders.create` does not affect `globex:EXTERNAL_API:orders.create`.

See [ARCHITECTURE.md](ARCHITECTURE.md) for the resource key model and [DRY_RUN.md](DRY_RUN.md) for calibrating thresholds before going LIVE on shared Redis state.
