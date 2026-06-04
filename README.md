# resilience-circuitbreaker

Distributed circuit breakers with tenant-aware resource isolation for multi-tenant SaaS platforms.

[![CI](https://github.com/blackblacktigerHQ/resilience-circuitbreaker/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/blackblacktigerHQ/resilience-circuitbreaker/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/com.blackblacktiger/resilience-circuitbreaker-core)](https://central.sonatype.com/artifact/com.blackblacktiger/resilience-circuitbreaker-core)
![Java](https://img.shields.io/badge/Java-21-orange)
![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)

> **Protect individual tenants and resources, not just applications.**
>
> One unhealthy customer integration should not degrade every other customer on your platform. Resilience Circuit Breaker provides tenant-aware, resource-level isolation for modern SaaS systems.

## Architecture

Call sites resolve a **ResourceKey** (`{tenantId}:{resourceType}:{resourceId}`). The circuit breaker reads and writes state through a pluggable store — in-memory for single JVM, Redis for shared state across replicas.

```
Application
      |
  ResourceKey
      |
Circuit Breaker
      |
 State Store
   /       \
Memory    Redis
```

In a distributed deployment, every instance shares one circuit per resource key via Redis:

```
Pod A ──┐
Pod B ──┼── Redis
Pod C ──┘
```

Full module layout, state machine, and resource-key examples: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Why Resilience Circuit Breaker?

Built after real production incidents in a multi-tenant SaaS platform — slow external dependencies, request pileups, and noisy-neighbor effects. The long-form story is in [docs/WHY.md](docs/WHY.md).

## Problem

Traditional circuit breakers are often tied to methods or a small static set of dependencies. In multi-tenant platforms, a failure in one customer's integration can saturate threads and raise latency for everyone else.

This library keys circuit state by **resource** — `{tenantId}:{resourceType}:{resourceId}` — not by Java method. Call sites that resolve to the same key share one circuit and one failure budget.

| Pattern | Example key |
|---------|-------------|
| Shared dependency | `GLOBAL:EXTERNAL_API:slack.sendMessage` |
| Per-tenant operation | `acme:EXTERNAL_API:payments.charge` |
| Dynamic per-entity (SpEL `#templateId` → `"42"`) | `GLOBAL:EXTERNAL_API:42` |

## Why Not Resilience4j?

Resilience4j is a mature, widely used library. It covers sliding windows, failure thresholds, slow-call detection, and Spring Boot integration well.

Resilience4j can be extended to achieve some of the patterns below, but this library makes them first-class concepts.

| Capability | Resilience4j | Resilience Circuit Breaker |
|------------|--------------|----------------------------|
| Count-based sliding windows | Yes | Yes |
| Time-based sliding windows | Yes | Yes |
| Failure-rate thresholds | Yes | Yes |
| Slow-call thresholds | Yes | Yes |
| Spring Boot integration | Yes | Yes |
| Named circuit breakers | Yes | Yes |
| Redis-backed shared state across instances | No built-in support | Yes |
| Tenant-aware resource isolation | Manual implementation | First-class |
| ResourceKey abstraction | Manual implementation | First-class |
| Shared circuit state across instances | Manual/custom implementation | Built-in |
| DRY_RUN mode | No first-class support | Built-in |
| Dynamic tenant + resource identification | Manual implementation | Built-in |
| SaaS resource-level protection model | Manual implementation | First-class |

## Features

Differentiation is in **how** circuits are scoped and operated — not in basic state machine mechanics:

- **Resource-level circuits** — protect dependencies and operations (`slack.sendMessage`, `payments.charge`), not individual methods
- **Tenant-aware keys** — isolate failures per customer (`GLOBAL` tenant when omitted)
- **ResourceKey abstraction** — `{tenantId}:{resourceType}:{resourceId}` with SpEL for dynamic ids
- **Distributed state** — Redis-backed store so all replicas share OPEN/CLOSED per key
- **DRY_RUN mode** — calibrate thresholds in production without blocking calls
- **Sliding windows** — count-based or time-based failure and slow-call rates
- **Spring Boot integration** — `@CircuitProtected` with SpEL and fallbacks
- **Pluggable stores and config** — in-memory, Redis, or custom `CircuitBreakerStateStore`

## State Lifecycle

```
CLOSED ──► OPEN ──► HALF_OPEN ──► CLOSED
```

- **CLOSED** — calls proceed; failure and slow-call rates are tracked in a sliding window
- **OPEN** — calls blocked (or routed to fallback) after thresholds are exceeded
- **HALF_OPEN** — limited trial calls to probe recovery before returning to CLOSED

**Operating modes:**

| Mode | Behavior |
|------|----------|
| **LIVE** | Enforces OPEN/HALF_OPEN blocking |
| **DRY_RUN** | State transitions normally; calls are never blocked — use to calibrate thresholds before going LIVE |

Details: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) · [docs/DRY_RUN.md](docs/DRY_RUN.md)

## When Should I Use This?

Use Resilience Circuit Breaker when:

- You run a multi-tenant SaaS platform
- Circuit state must be shared across multiple application instances
- You need tenant-aware isolation
- You want resource-level protection rather than method-level protection
- You want to calibrate thresholds safely using DRY_RUN mode

Consider Resilience4j when:

- Your application runs primarily within a single JVM
- Circuit breaker state does not need to be shared
- Named circuit breakers are sufficient
- You already use the Resilience4j ecosystem extensively

## Quick start

Artifacts are on Maven Central under `com.blackblacktiger`.

**Spring Boot** (recommended):

```xml
<dependency>
    <groupId>com.blackblacktiger</groupId>
    <artifactId>resilience-circuitbreaker-spring-boot-starter</artifactId>
    <version>0.1.1</version>
</dependency>
```

Protect a method:

```java
@CircuitProtected(
        resourceType = ResourceType.EXTERNAL_API,
        resourceId = "payments.charge",
        fallbackMethod = "chargeFallback")
public PaymentResult charge(PaymentRequest request) {
    return paymentClient.charge(request);
}

String chargeFallback(PaymentRequest request, Throwable cause) {
    return PaymentResult.unavailable();
}
```

**Core only** (no Spring):

```xml
<dependency>
    <groupId>com.blackblacktiger</groupId>
    <artifactId>resilience-circuitbreaker-core</artifactId>
    <version>0.1.1</version>
</dependency>
```

```java
ResourceKey key = ResourceKey.global(ResourceType.EXTERNAL_API, "payments.charge");
registry.get(key).execute(() -> paymentClient.charge(request));
```

Global defaults in Spring (`application.yml`):

```yaml
resilience:
  circuitbreaker:
    defaults:
      failure-count-threshold: 5
      minimum-number-of-calls: 10
      open-state-duration-in-secs: 60
```

Override precedence and builder behavior: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md#configuration-resolution).

### SpEL and method parameter names

When `resourceId` or `tenantId` uses SpEL with bare parameter names (for example `#templateId`), the Java compiler must retain parameter names. Enable `-parameters` in your build:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <configuration>
        <parameters>true</parameters>
    </configuration>
</plugin>
```

This library's parent POM and the [spring-boot-example](examples/spring-boot-example) enable this by default. Without it, SpEL resolution fails at runtime with an unknown property error.

## Examples

Runnable Spring Boot examples with copy-paste `curl` walkthroughs: [examples/README.md](examples/README.md)

| Example | What it demonstrates |
|---------|---------------------|
| [spring-boot-example](examples/spring-boot-example) | Baseline: LIVE + fallback, DRY_RUN, programmatic API |
| [webhook-delivery-example](examples/webhook-delivery-example) | Tenant webhook isolation + DRY_RUN calibration |
| [payment-gateway-example](examples/payment-gateway-example) | Payment provider protection + fallback |
| [llm-provider-example](examples/llm-provider-example) | LLM slow-call thresholds + DRY_RUN |
| [search-query-example](examples/search-query-example) | Expensive search query isolation |
| [workflow-retry-example](examples/workflow-retry-example) | Workflow retry storm protection |
| [redis-shared-state-example](examples/redis-shared-state-example) | Shared state across JVMs via Redis |

### Quick start (baseline)

```bash
mvn -pl examples/spring-boot-example spring-boot:run
```

```bash
curl -X POST "http://localhost:8080/api/demo/simulate-failures?enabled=true"
curl -X POST http://localhost:8080/api/slack/messages \
  -H "Content-Type: application/json" -d '{"message":"hello"}'
```

See [examples/spring-boot-example/README.md](examples/spring-boot-example/README.md) for the full walkthrough.

## Redis dependency

Add Redis when multiple replicas must share circuit state:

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
```

Setup, key layout, Redis availability, and operations: [docs/REDIS.md](docs/REDIS.md).

Multi-instance demo: [examples/redis-shared-state-example](examples/redis-shared-state-example).

## Observability

With Spring Boot Actuator and Micrometer on the classpath, counters are published for blocked calls, successes, failures, state changes, and DRY_RUN would-block events. Tag dimensions: `tenantId`, `resourceType`, `resourceId`, `state`, `mode`. Disable with `resilience.circuitbreaker.metrics.enabled=false`. Details: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md#observability-spring).

## Quality

- Published to [Maven Central](https://central.sonatype.com/artifact/com.blackblacktiger/resilience-circuitbreaker-core)
- [GitHub Actions CI](https://github.com/blackblacktigerHQ/resilience-circuitbreaker/actions/workflows/ci.yml)
- Unit tests (core)
- Contract tests (core)
- Redis integration tests
- Spring integration tests

Run locally: `mvn test` · Redis ITs: `mvn verify -Predis -pl resilience-circuitbreaker-redis -am` · Spring ITs: `mvn verify -Pspring -pl resilience-circuitbreaker-spring -am`

## External validation

v0.1.1 passed the external black-box testbed (**12/12** passing: **3/3** unit, **10/10** integration) covering LIVE/DRY_RUN modes, tenant and resource isolation, Redis shared state, Redis outage handling, slow-call thresholds, and type-level config overrides. Details: [docs/VALIDATION.md](docs/VALIDATION.md).

## Roadmap

### 0.2.x

- Additional observability
- Enhanced metrics support
- Additional state stores

### Future

- Multi-region support
- Event streaming integration
- Advanced tenant controls

## Documentation

| Document | Description |
|----------|-------------|
| [docs/WHY.md](docs/WHY.md) | Production story and design motivation |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Modules, state machine, HLD diagrams |
| [docs/DRY_RUN.md](docs/DRY_RUN.md) | Safe calibration before LIVE |
| [docs/REDIS.md](docs/REDIS.md) | Distributed state with Redis |
| [docs/VALIDATION.md](docs/VALIDATION.md) | External black-box testbed results (v0.1.1) |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Development, testing, contribution guide |
| [RELEASING.md](RELEASING.md) | Release and Maven Central publish |

## License

Apache License 2.0 — see [LICENSE](LICENSE).
