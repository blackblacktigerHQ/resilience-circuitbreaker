# resilience-circuitbreaker

Distributed, resource-level circuit breaker library for Java 21.

Circuit breaker state is keyed by **resource** (for example `GLOBAL:EXTERNAL_API:slack.sendMessage`), not by Java method. Multiple methods or services that resolve to the same resource key share one circuit.

## Configuration

Configuration is supplied through `CircuitBreakerConfig` and resolved at runtime by a
`CircuitBreakerConfigRepository` implementation (for example `InMemoryCircuitBreakerConfigRepository`).

### Default values

| Setting | Default | Description |
|---------|---------|-------------|
| `mode` | `LIVE` | Enforce blocking (`LIVE`) or observe only (`DRY_RUN`) |
| `failureThreshold` | `5` | Absolute failure count that opens the circuit |
| `minimumNumberOfCalls` | `10` | Minimum calls before rate-based rules are evaluated |
| `slidingWindowSize` | `100` | Recent calls tracked for rate calculations |
| `failureRateThresholdPercentage` | `50` | Failure rate (0–100) that can open the circuit |
| `slowCallThreshold` | `2s` | Duration above which a call is counted as slow |
| `slowCallRateThresholdPercentage` | `50` | Slow-call rate (0–100) that can open the circuit |
| `openStateDuration` | `60s` | Time spent in `OPEN` before moving to `HALF_OPEN` |
| `halfOpenMaxCalls` | `3` | Maximum trial calls allowed in `HALF_OPEN` |
| `halfOpenSuccessThreshold` | `2` | Successful trials required to return to `CLOSED` |
| `ignoredExceptions` | _(none)_ | Exceptions that never count as failures |
| `permittedExceptions` | _(empty)_ | When set, only these exceptions count as failures |
| `eventPublishingEnabled` | `true` | Whether events are sent to the configured publisher |

Constants for all defaults are defined on `CircuitBreakerConfig` (for example
`CircuitBreakerConfig.DEFAULT_FAILURE_THRESHOLD`).

### When the circuit opens

While the circuit is **CLOSED**, it moves to **OPEN** when **any** of the following is true:

1. `failureCount >= failureThreshold`
2. `totalCallCount >= minimumNumberOfCalls` **and**
   `failureRate >= failureRateThresholdPercentage`
3. `totalCallCount >= minimumNumberOfCalls` **and**
   `slowCallRate >= slowCallRateThresholdPercentage`

Failure rate and slow-call rate are computed from a sliding window of the most recent
`slidingWindowSize` calls.

While **HALF_OPEN**, a single failed trial call immediately reopens the circuit.

### State lifecycle

```
CLOSED ──(open rules met)──► OPEN ──(openStateDuration elapsed)──► HALF_OPEN
  ▲                                    │
  │                                    └──(trial failure)──┘
  └──(halfOpenSuccessThreshold successes)──┘
```

- **OPEN + LIVE**: calls are blocked (`CircuitBreakerOpenException`).
- **OPEN + DRY_RUN**: calls proceed; a `DRY_RUN_WOULD_BLOCK` event is emitted.
- **HALF_OPEN**: up to `halfOpenMaxCalls` trial calls are allowed; extra trials are blocked in LIVE mode.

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
        .failureThreshold(3)
        .minimumNumberOfCalls(3)
        .openStateDuration(Duration.ofSeconds(30))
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

Import `CircuitBreakerAutoConfiguration` and customize thresholds on the auto-configured
repository (do not declare a second `circuitBreakerConfigRepository` bean):

```java
@SpringBootApplication
@Import(CircuitBreakerAutoConfiguration.class)
public class Application { ... }

@Configuration
class DemoConfig {
    @Bean
    ApplicationRunner demoThresholds(CircuitBreakerConfigRepository repository) {
        return args -> {
            if (repository instanceof InMemoryCircuitBreakerConfigRepository inMemory) {
                CircuitBreakerConfig demo = CircuitBreakerConfig.builder()
                        .failureThreshold(3)
                        .minimumNumberOfCalls(3)
                        .build();
                inMemory.registerTypeOverride(ResourceType.EXTERNAL_API, demo);
            }
        };
    }
}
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

See [`examples/spring-boot-example`](examples/spring-boot-example) for annotation-based and
programmatic usage with a runnable Spring Boot demo.

```bash
mvn -pl examples/spring-boot-example spring-boot:run
```
