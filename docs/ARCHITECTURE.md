# Architecture

High-level design of Resilience Circuit Breaker for Java 21.

## Resource identity

Circuit state is keyed by **resource**, not by Java method or HTTP route.

```
{tenantId}:{resourceType}:{resourceId}
```

`resourceId` is always stored as a **string** (including numeric values resolved from SpEL).

### Examples

| How `resourceId` is set | Canonical key | Sharing |
|-------------------------|---------------|---------|
| Literal `"slack.sendMessage"` | `GLOBAL:EXTERNAL_API:slack.sendMessage` | All Slack send call sites share one circuit |
| Literal `"payments.charge"` with tenant | `acme:EXTERNAL_API:payments.charge` | All charge calls for tenant `acme` share one circuit |
| SpEL `#templateId` (method arg `42`) | `GLOBAL:EXTERNAL_API:42` | One circuit per template id (`String.valueOf(42)`) |

Fixed strings (`slack.sendMessage`, `payments.charge`) model **one circuit per dependency or operation**. Dynamic SpEL (`#templateId`) models **per-entity isolation** when each resolved id should have its own failure budget.

```java
// Literal — shared dependency
@CircuitProtected(resourceType = EXTERNAL_API, resourceId = "slack.sendMessage")

// Literal + tenant — shared per tenant
@CircuitProtected(resourceType = EXTERNAL_API, resourceId = "payments.charge", tenantId = "acme")

// Dynamic — SpEL; templateId 42L → resourceId "42"
@CircuitProtected(resourceType = EXTERNAL_API, resourceId = "#templateId")
void executeTemplate(long templateId) { ... }
```

- **tenantId** — isolates customers (`GLOBAL` when omitted)
- **resourceType** — category such as `EXTERNAL_API`, `DATABASE`, `CACHE`
- **resourceId** — literal string or SpEL expression (Spring); resolved values are always strings

Multiple call sites that resolve to the same key share one circuit and one failure budget.


## Why resource-level circuits?

When a circuit breaker is scoped to a **Java method**, each annotated method gets its own failure budget — even when every call site hits the same downstream dependency.

Consider three services that all call Slack:

```
SlackService.send()
NotificationService.sendSlack()
WorkflowEngine.sendSlack()
        │
        └──► same external API (Slack)
```

| Scoping | Result |
|---------|--------|
| **Method-level** | Three independent circuits — Slack can look healthy on one path while another keeps failing and consuming threads |
| **Resource-level** (`resourceId = "slack.sendMessage"`) | One circuit, one failure budget — when Slack is unhealthy, every call site sees OPEN together |

Resource keys decouple circuit state from where in your codebase the call happens. Any method that resolves to the same `ResourceKey` shares state.
## Modules

| Module | Role |
|--------|------|
| `resilience-circuitbreaker-core` | State machine, config, registry, sliding windows, events — no Spring/Redis |
| `resilience-circuitbreaker-redis` | `CircuitBreakerStateStore` backed by Redis (Lettuce) |
| `resilience-circuitbreaker-spring` | `@CircuitProtected` AOP, SpEL key resolution, auto-configuration |
| `resilience-circuitbreaker-spring-boot-starter` | Aggregates spring + optional Redis wiring |

Extension points: `CircuitBreakerStateStore`, `CircuitBreakerConfigRepository`, `CircuitBreakerEventPublisher`, `CircuitBreakerTransitionPolicy`.

## Component view

```mermaid
flowchart TB
    subgraph spring [Spring layer]
        AOP["CircuitProtectedAspect"]
        SpEL["SpringExpressionResourceKeyResolver"]
    end

    subgraph core [Core]
        Registry["CircuitBreakerRegistry"]
        CB["CircuitBreaker"]
        Policy["CircuitBreakerTransitionPolicy"]
        ConfigRepo["CircuitBreakerConfigRepository"]
        Events["CircuitBreakerEventPublisher"]
    end

    subgraph store [State store]
        Memory["InMemoryCircuitBreakerStateStore"]
        Redis["RedisCircuitBreakerStateStore"]
    end

    AOP --> SpEL
    AOP --> Registry
    Registry --> CB
    CB --> Policy
    CB --> ConfigRepo
    CB --> Memory
    CB --> Redis
    CB --> Events
```

## Request path (Spring)

```mermaid
sequenceDiagram
    participant App as Application method
    participant Aspect as CircuitProtectedAspect
    participant Resolver as ResourceKeyResolver
    participant Registry as CircuitBreakerRegistry
    participant Store as CircuitBreakerStateStore

    App->>Aspect: @CircuitProtected call
    Aspect->>Resolver: resolve tenantId + resourceId
    Resolver-->>Aspect: ResourceKey
    Aspect->>Registry: get(ResourceKey)
    Registry->>Store: load / update snapshot
    Aspect->>Aspect: tryAcquirePermission
    alt allowed
        Aspect->>App: proceed()
        Aspect->>Registry: recordSuccess / recordFailure
    else blocked LIVE
        Aspect-->>App: fallback or CircuitBreakerOpenException
    end
```

## State machine

While **CLOSED**, the circuit opens when any open rule is met (absolute failure count, failure rate, slow-call rate, or slow-call count after `minimumNumberOfCalls`).

```
CLOSED ──(open rules met)──► OPEN ──(openStateDuration elapsed)──► HALF_OPEN
  ▲                                    │
  │                                    └──(trial failure)──┘
  └──(halfOpenSuccessThreshold successes)──┘
```

| State | LIVE behavior | DRY_RUN behavior |
|-------|---------------|------------------|
| CLOSED | Calls proceed; outcomes recorded | Same |
| OPEN | Calls blocked (or fallback) | Calls proceed; `DRY_RUN_WOULD_BLOCK` logged |
| HALF_OPEN | Limited trial calls | Same recording; blocking skipped in DRY_RUN |

**HALF_OPEN** uses trial counters (`halfOpenMaxCallsCount`, `halfOpenSuccessThresholdCount`), not the sliding window.

**CLOSED** uses a count-based or time-based sliding window for failure and slow-call rates.

Transition decisions live in `CircuitBreakerTransitionPolicy` (default: `DefaultCircuitBreakerTransitionPolicy`). Stores persist snapshots only.

## Configuration resolution

`InMemoryCircuitBreakerConfigRepository` resolves in order (highest precedence first):

1. Exact `ResourceKey` override — `registerOverride(key, config)`
2. `ResourceType` override — `registerTypeOverride(type, config)`
3. Global default — constructor argument or Spring `resilience.circuitbreaker.defaults.*`

Spring Boot binds global defaults from `application.yml` only. Per-resource and per-type overrides are registered programmatically on `InMemoryCircuitBreakerConfigRepository` (or a custom `CircuitBreakerConfigRepository`).

### Builder defaults vs repository templates

| API | Default source |
|-----|----------------|
| `CircuitBreakerConfig.builder()` | Library constants (`DEFAULT_*` fields). Does **not** read from a repository. |
| `CircuitBreakerConfig.globalDefaults()` | Same as `builder().build()`. |
| `config.toBuilder()` | Copies all fields from `config`. |

There is **no field-level merge** across precedence levels. A type override is a full config template: unset fields on that template retain whatever values were on the config object you registered, not values from the global default.

To inherit global defaults and change one field:

```java
repository.registerTypeOverride(
        ResourceType.EXTERNAL_API,
        globalDefault.toBuilder().failureCountThreshold(3).build());
```

`@CircuitProtected(mode = …)` overrides **mode** for that method only; it does not change other config fields.

## Observability (Spring)

When Spring Boot Actuator and Micrometer are on the classpath and `resilience.circuitbreaker.metrics.enabled=true` (default), the event publisher emits these counters:

| Metric | When incremented |
|--------|------------------|
| `circuitbreaker.calls.blocked` | LIVE call rejected (OPEN or half-open limit) |
| `circuitbreaker.calls.success` | Successful protected call |
| `circuitbreaker.calls.failure` | Counted failure |
| `circuitbreaker.state.changed` | CLOSED ↔ OPEN ↔ HALF_OPEN transition |
| `circuitbreaker.dryrun.would_block` | DRY_RUN call that LIVE would block |

Tags: `tenantId`, `resourceType`, `resourceId`, `state`, `mode`.

Metrics are optional — without a `MeterRegistry` bean, only logging event publishing is used. The core module has no Actuator dependency.

## Distributed state

For a single JVM, use `InMemoryCircuitBreakerStateStore`. For multiple replicas, use a shared store (typically Redis) so all instances see the same OPEN/CLOSED state per resource key. See [REDIS.md](REDIS.md).
