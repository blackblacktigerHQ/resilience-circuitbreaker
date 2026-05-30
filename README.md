# resilience-circuitbreaker

[![CI](https://github.com/blackblacktigerHQ/resilience-circuitbreaker/actions/workflows/ci.yml/badge.svg?branch=v0.1.0)](https://github.com/blackblacktigerHQ/resilience-circuitbreaker/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/com.blackblacktiger/resilience-circuitbreaker-core)](https://central.sonatype.com/artifact/com.blackblacktiger/resilience-circuitbreaker-core)
![Java](https://img.shields.io/badge/Java-21-orange)
![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)

Distributed, resource-level circuit breaker library for Java 21.

Circuit breaker state is keyed by **resource** (for example `GLOBAL:EXTERNAL_API:slack.sendMessage`), not by Java method. Multiple methods or services that resolve to the same resource key share one circuit.

## Getting started

Artifacts are published to Maven Central under `com.blackblacktiger`.

**Spring Boot** (recommended):

```xml
<dependency>
    <groupId>com.blackblacktiger</groupId>
    <artifactId>resilience-circuitbreaker-spring-boot-starter</artifactId>
    <version>0.1.0</version>
</dependency>
```

For Redis-backed distributed state, also add:

```xml
<dependency>
    <groupId>com.blackblacktiger</groupId>
    <artifactId>resilience-circuitbreaker-redis</artifactId>
    <version>0.1.0</version>
</dependency>
```

**Core only** (no Spring):

```xml
<dependency>
    <groupId>com.blackblacktiger</groupId>
    <artifactId>resilience-circuitbreaker-core</artifactId>
    <version>0.1.0</version>
</dependency>
```

While developing from source, use `0.1.0-SNAPSHOT` after `mvn install`. See [RELEASING.md](RELEASING.md) for the Maven Central publish process.

## Testing

```bash
mvn test    # unit + contract tests (default; no Docker)
```

Integration tests are opt-in via Maven profiles:

```bash
mvn verify -Predis -pl resilience-circuitbreaker-redis -am    # Redis ITs (requires Docker)
mvn verify -Pspring -pl resilience-circuitbreaker-spring -am  # Spring ITs
mvn verify -Pall-tests                                        # everything
```

See [CONTRIBUTING.md — Testing](CONTRIBUTING.md#testing) for tags, profiles, and what each suite covers.

## Configuration

Configuration is supplied through `CircuitBreakerConfig` and resolved at runtime by a
`CircuitBreakerConfigRepository` implementation (for example `InMemoryCircuitBreakerConfigRepository`).

### Default values

| Setting | Default constant | Default value |
|---------|------------------|---------------|
| `mode` | — | `LIVE` |
| `failureCountThreshold` | `DEFAULT_FAILURE_COUNT_THRESHOLD` | `5` |
| `minimumNumberOfCalls` | `DEFAULT_MINIMUM_NUMBER_OF_CALLS` | `10` |
| `slidingWindowType` | `DEFAULT_SLIDING_WINDOW_TYPE` | `COUNT_BASED` |
| `slidingWindowSizeInCalls` | `DEFAULT_SLIDING_WINDOW_SIZE_IN_CALLS` | `100` |
| `slidingWindowDurationInSecs` | `DEFAULT_SLIDING_WINDOW_DURATION_IN_SECS` | `60` |
| `failureRateThresholdPercentage` | `DEFAULT_FAILURE_RATE_THRESHOLD_PERCENTAGE` | `50` |
| `slowCallThresholdInSecs` | `DEFAULT_SLOW_CALL_THRESHOLD_IN_SECS` | `2` |
| `slowCallCountThreshold` | `DEFAULT_SLOW_CALL_COUNT_THRESHOLD` | disabled (`Integer.MAX_VALUE`) |
| `slowCallRateThresholdPercentage` | `DEFAULT_SLOW_CALL_RATE_THRESHOLD_PERCENTAGE` | `50` |
| `openStateDurationInSecs` | `DEFAULT_OPEN_STATE_DURATION_IN_SECS` | `60` |
| `halfOpenMaxCallsCount` | `DEFAULT_HALF_OPEN_MAX_CALLS_COUNT` | `3` |
| `halfOpenSuccessThresholdCount` | `DEFAULT_HALF_OPEN_SUCCESS_THRESHOLD_COUNT` | `2` |
| `ignoredExceptions` | — | _(none)_ |
| `permittedExceptions` | — | _(empty)_ |
| `eventPublishingEnabled` | — | `true` |

Constants for all defaults are defined on `CircuitBreakerConfig` (for example
`CircuitBreakerConfig.DEFAULT_FAILURE_COUNT_THRESHOLD`,
`CircuitBreakerConfig.DEFAULT_OPEN_STATE_DURATION_IN_SECS`).

### Sliding window (CLOSED state only)

Failure rate and slow-call rate are computed from a **sliding window** while the circuit is
**CLOSED**. **HALF_OPEN** uses trial call counters (`halfOpenMaxCallsCount`,
`halfOpenSuccessThresholdCount`); **OPEN** uses `openUntil` timeout only.

Set `slidingWindowType` to choose how recent calls are tracked:

| Type | Config | Behavior |
|------|--------|----------|
| `COUNT_BASED` | `slidingWindowSizeInCalls` | Rates over the last N recorded calls (ring buffer). |
| `TIME_BASED` | `slidingWindowDurationInSecs` | Rates over calls recorded within the configured duration. |

**Count-based example** — open when half of the last 20 calls fail or are slow:

```java
CircuitBreakerConfig.builder()
    .slidingWindowType(SlidingWindowType.COUNT_BASED)
    .slidingWindowSizeInCalls(20)
    .minimumNumberOfCalls(10)
    .failureRateThresholdPercentage(50)
    .slowCallRateThresholdPercentage(50)
    .slowCallThresholdInSecs(2)
    .build();
```

**Time-based example** — open when half of calls in the last 60 seconds fail or are slow:

```java
CircuitBreakerConfig.builder()
    .slidingWindowType(SlidingWindowType.TIME_BASED)
    .slidingWindowDurationInSecs(60)
    .minimumNumberOfCalls(10)
    .failureRateThresholdPercentage(50)
    .slowCallRateThresholdPercentage(50)
    .slowCallThresholdInSecs(2)
    .build();
```

Spring Boot (`application.yml`):

```yaml
resilience:
  circuitbreaker:
    defaults:
      sliding-window-type: COUNT_BASED   # or TIME_BASED
      sliding-window-size-in-calls: 20   # COUNT_BASED
      sliding-window-duration-in-secs: 60  # TIME_BASED
      minimum-number-of-calls: 10
```

### When the circuit opens

While the circuit is **CLOSED**, it moves to **OPEN** when **any** of the following is true:

1. `failureCount >= failureCountThreshold` (absolute; ignores `minimumNumberOfCalls`)
2. `totalCallCount >= minimumNumberOfCalls` **and**
   `failureRatePercentage >= failureRateThresholdPercentage`
3. `totalCallCount >= minimumNumberOfCalls` **and**
   `slowCallCount >= slowCallCountThreshold` (when enabled; default disabled)
4. `totalCallCount >= minimumNumberOfCalls` **and**
   `slowCallRatePercentage >= slowCallRateThresholdPercentage`

Failure rate and slow-call rate are computed from the sliding window described above.
Rate-based and slow-call-count transitions require at least `minimumNumberOfCalls` in the window.
`failureCountThreshold` opens the circuit immediately (absolute safety threshold).

State transitions are evaluated by an internal `CircuitBreakerTransitionPolicy` (default
implementation preserves the rules above). Sliding windows supply metrics only; they do not
decide transitions.

While **HALF_OPEN**, a single failed trial call immediately reopens the circuit.
Trial success/failure uses `halfOpenAttemptCount` and `halfOpenSuccessCount`, not the sliding window.

### State lifecycle

```
CLOSED ──(open rules met)──► OPEN ──(openStateDurationInSecs elapsed)──► HALF_OPEN
  ▲                                    │
  │                                    └──(trial failure)──┘
  └──(halfOpenSuccessThresholdCount successes)──┘
```

- **OPEN + LIVE**: calls are blocked (`CircuitBreakerOpenException`).
- **OPEN + DRY_RUN**: calls proceed; `DRY_RUN_WOULD_BLOCK` and calibration metadata are logged.
- **HALF_OPEN**: up to `halfOpenMaxCallsCount` trial calls are allowed; extra trials are blocked in LIVE mode.

## Calibrating configuration with DRY_RUN

Use **DRY_RUN** before LIVE to observe real traffic and derive thresholds from logs without blocking
production calls. State still transitions (CLOSED → OPEN → HALF_OPEN → CLOSED) so you can measure
timing and counts; only call rejection is skipped.

### Workflow

1. Deploy with `mode = DRY_RUN` (globally or per method via `@CircuitProtected(mode = DRY_RUN)`).
2. Run representative traffic for your dependency.
3. Search logs for `circuit-breaker calibration` (emitted by `LoggingCircuitBreakerEventPublisher`).
4. Copy observed values into `CircuitBreakerConfig` and switch to **LIVE**.

### Log events to watch

| Event | Use it to tune |
|-------|----------------|
| `STATE_CHANGED` → `OPEN` | `failureCountThreshold`, rate thresholds, `minimumNumberOfCalls` |
| `DRY_RUN_WOULD_BLOCK` | Impact if LIVE had been enabled (volume of blocked calls) |
| `SLOW_CALL` + `durationMs` | `slowCallThresholdInSecs` (e.g. p95/p99 latency) |
| `STATE_CHANGED` `OPEN` → `HALF_OPEN` | `openStateDurationInSecs` (compare timestamps / `snapshot.openUntil`) |
| `HALF_OPEN_TRIAL_*` | `halfOpenMaxCallsCount`, `halfOpenSuccessThresholdCount` |

Calibration log lines include counters (`failureCount`, `totalCallCount`, rates), optional
`durationMs`, and `metadata` with the **configured thresholds** alongside **observed snapshot**
values for comparison.

Example log line (abbreviated):

```text
circuit-breaker calibration type=STATE_CHANGED resource=GLOBAL:EXTERNAL_API:email.send mode=DRY_RUN
  oldState=CLOSED newState=OPEN reason=Failure threshold reached
  failureCount=3 totalCallCount=3 failureRate=100.0
  metadata={config.failureCountThreshold=3, config.openStateDurationInSecs=30, ...}
```

From this you might decide: keep `failureCountThreshold=3`, or raise it if the open was too sensitive;
adjust `openStateDurationInSecs` after measuring time spent in OPEN.

### Mapping observations to config fields

| Observation in logs | Suggested config |
|---------------------|------------------|
| `failureCount` when reason is `Failure threshold reached` | `failureCountThreshold` |
| `totalCallCount` when reason is rate-based | `minimumNumberOfCalls` |
| `failureRate` when reason is `Failure rate threshold exceeded` | `failureRateThresholdPercentage` |
| `durationMs` on `SLOW_CALL` events | `slowCallThresholdInSecs` |
| `slowCallRate` when reason is `Slow call rate threshold exceeded` | `slowCallRateThresholdPercentage` |
| Time between OPEN and HALF_OPEN transitions | `openStateDurationInSecs` |
| Trial calls during HALF_OPEN | `halfOpenMaxCallsCount` |
| Successes before CLOSED | `halfOpenSuccessThresholdCount` |
| Count of `DRY_RUN_WOULD_BLOCK` | Validate whether LIVE would block too often |

### Spring example (DRY_RUN)

```java
@CircuitProtected(
        resourceType = ResourceType.EXTERNAL_API,
        resourceId = "email.send",
        mode = CircuitBreakerMode.DRY_RUN)
public String sendEmail(String message) {
    return emailClient.send(message);
}
```

The example app exposes this at `POST /api/email/messages` while Slack remains LIVE with fallback.

Try calibration locally:

```bash
# Start app, enable failures, trigger DRY_RUN email calls
curl -X POST "http://localhost:8080/api/demo/simulate-failures?enabled=true"
curl -X POST http://localhost:8080/api/email/messages -H "Content-Type: application/json" -d '{"message":"hello"}'

# Inspect circuit state (still transitions in DRY_RUN)
curl http://localhost:8080/api/circuit-breakers/GLOBAL/EXTERNAL_API/email.send/state
```

Compare with LIVE Slack (`POST /api/slack/messages`) which returns a fallback once the circuit opens.

### Exception classification

| Configuration | Behavior |
|---------------|----------|
| `ignoredExceptions` | Never counted as failures |
| `permittedExceptions` empty (default) | All non-ignored exceptions count as failures |
| `permittedExceptions` non-empty | **Only** matching exceptions count as failures |

Use `config.countsAsFailure(throwable)` to check classification programmatically.

### Override resolution

`InMemoryCircuitBreakerConfigRepository` resolves config in this order:

1. Exact `ResourceKey` override (`registerOverride`)
2. `ResourceType` override (`registerTypeOverride`)
3. Global default

### Programmatic setup

```java
CircuitBreakerConfig strict = CircuitBreakerConfig.builder()
        .failureCountThreshold(3)
        .minimumNumberOfCalls(3)
        .openStateDurationInSecs(30)
        .build();

InMemoryCircuitBreakerConfigRepository configRepository =
        InMemoryCircuitBreakerConfigRepository.withDefaults()
                .registerTypeOverride(ResourceType.EXTERNAL_API, strict);

CircuitBreakerRegistry registry = new DefaultCircuitBreakerRegistry(
        configRepository,
        new InMemoryCircuitBreakerStateStore(),
        new LoggingCircuitBreakerEventPublisher());

ResourceKey key = ResourceKey.global(ResourceType.EXTERNAL_API, "slack.sendMessage");
registry.get(key).execute(() -> client.sendMessage(request));
```

### Spring setup

Add the Spring Boot starter (auto-configuration is discovered automatically):

```xml
<dependency>
    <groupId>com.blackblacktiger</groupId>
    <artifactId>resilience-circuitbreaker-spring-boot-starter</artifactId>
    <version>0.1.0</version>
</dependency>
```

Configure global defaults in `application.yml`:

```yaml
resilience:
  circuitbreaker:
    enabled: true
    store-type: redis   # use memory only for single-instance local dev
    defaults:
      failure-count-threshold: 5
      minimum-number-of-calls: 10
      open-state-duration-in-secs: 60
    redis:
      host: localhost
      port: 6379
      database: 0
      # password: secret
      # url: redis://user:secret@redis-host:6379/0   # optional full URI override
```

For Redis, add `resilience-circuitbreaker-redis` to the classpath and set `store-type: redis`.
Connection details use **host/port/password** (Spring-friendly) or a single **`url`** override
(Lettuce URI — useful for TLS, ACL usernames, or cloud provider connection strings).

**In-memory vs Redis:** the in-memory store keeps state inside each JVM. It works for local
development or a single replica, but **not** for distributed Spring Boot (multiple pods/instances)
because each instance tracks its own failure counts and OPEN/CLOSED state independently.
Use Redis (or another shared `CircuitBreakerStateStore`) when replicas must share one circuit
per resource key.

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

Customize thresholds at runtime on the auto-configured repository (do not declare a second
`circuitBreakerConfigRepository` bean unless you replace the default with `@Primary`):

```java
@SpringBootApplication
public class Application { ... }

@Configuration
class DemoConfig {
    @Bean
    ApplicationRunner demoThresholds(CircuitBreakerConfigRepository repository) {
        return args -> {
            if (repository instanceof InMemoryCircuitBreakerConfigRepository inMemory) {
                CircuitBreakerConfig demo = CircuitBreakerConfig.builder()
                        .failureCountThreshold(3)
                        .minimumNumberOfCalls(3)
                        .build();
                inMemory.registerTypeOverride(ResourceType.EXTERNAL_API, demo);
            }
        };
    }
}
```

Replace any default bean by providing your own and marking it `@Primary`, or set
`resilience.circuitbreaker.enabled=false` to disable auto-configuration entirely.

### Actuator health and metrics

Add `spring-boot-starter-actuator`. When a `MeterRegistry` is present, the starter
records event counters (`circuitbreaker.calls.blocked`, `circuitbreaker.calls.success`, etc.)
and registry gauges (`circuitbreaker.open.count`, `circuitbreaker.known.count`).

Health indicator `circuitBreaker` reports **DEGRADED** when any known circuit is OPEN:

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,metrics
  health:
    circuitbreaker:
      enabled: true

resilience:
  circuitbreaker:
    health:
      enabled: true
    metrics:
      enabled: true
```

`@CircuitProtected(mode = CircuitBreakerMode.DRY_RUN)` overrides the config mode for that
method without changing shared circuit state keyed by resource.

### Events

When `eventPublishingEnabled` is `true`, the registry's `CircuitBreakerEventPublisher`
receives events (`STATE_CHANGED`, `CALL_BLOCKED`, `CALL_SUCCESS`, `DRY_RUN_WOULD_BLOCK`, etc.).

Wire the publisher when constructing `DefaultCircuitBreakerRegistry`:

```java
new DefaultCircuitBreakerRegistry(
        configRepository,
        stateStore,
        new LoggingCircuitBreakerEventPublisher()); // or NoOpCircuitBreakerEventPublisher.INSTANCE
```

Event publishing failures never interrupt the protected business call.

### Example application

See [`examples/spring-boot-example`](examples/spring-boot-example) for:

- **LIVE** Slack calls with fallback (`POST /api/slack/messages`)
- **DRY_RUN** email calibration (`POST /api/email/messages`)
- Programmatic ticket creation (`POST /api/tickets`)
- SpEL template execution (`POST /api/templates/execute`)

**Redis-backed (default — shared state across instances):**

```bash
cd examples/spring-boot-example
docker compose up -d
mvn spring-boot:run
```

Circuit state is stored under Redis hash keys such as
`cb:GLOBAL:EXTERNAL_API:slack.sendMessage:state`.

**In-memory (single JVM only, no Redis):**

```bash
mvn -pl examples/spring-boot-example spring-boot:run -Dspring-boot.run.profiles=memory
```

Use the `memory` profile only for local single-instance runs. It does not share state across
replicas in a distributed deployment.
