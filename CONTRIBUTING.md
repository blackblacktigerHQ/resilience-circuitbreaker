# Contributing to resilience-circuitbreaker

Thank you for your interest in contributing. This project provides **resource-level**
circuit breakers: protection is keyed by **dependency identity**, not by Java method
or HTTP route. Multiple call sites that share the same resource (for example
`GLOBAL:EXTERNAL_API:slack.sendMessage`) share one circuit and one failure budget.

---

## What we are building

### Core idea

Most circuit breaker libraries tie state to a **method** or **annotation site**.
We tie state to a **resource** — an external dependency you want to protect:

```
{tenantId}:{resourceType}:{resourceId}
```

Example: `GLOBAL:EXTERNAL_API:email.send`

That means:

- Two services calling the same Slack API share one breaker.
- Configuration is per resource type or per resource key, not per class.
- Distributed deployments can share state via a pluggable store (Redis today).

### Operating modes

| Mode | Behavior |
|------|----------|
| **LIVE** | Enforces OPEN/HALF_OPEN blocking. |
| **DRY_RUN** | Never blocks. State still transitions; events and logs are used to **calibrate** thresholds before going LIVE. |

DRY_RUN is a first-class feature, not a debug flag. Contributions that weaken observability
or calibration metadata need strong justification.

### Design principles

When proposing changes, align with these:

1. **Resource identity is structured** — use `ResourceKey` / `ResourceType`, not ad-hoc strings.
2. **Core stays framework-agnostic** — no Spring or Redis in `resilience-circuitbreaker-core`.
3. **State machine is centralized** — transition policy and coordination live in `CircuitBreakerStateCoordinator` + `CircuitBreakerTransitionPolicy`; stores are persistence only.
4. **Config names carry units** — e.g. `failureCountThreshold`, `openStateDurationInSecs`, `failureRateThresholdPercentage`.
5. **Events must not break callers** — publishing failures are swallowed; protected calls always proceed or fail on their own merits.
6. **Minimal public surface** — prefer package-private internals; expose only what integrators need.

---

## Repository layout (Java)

| Module | Purpose |
|--------|---------|
| `resilience-circuitbreaker-core` | State machine, config, registry, events — **no optional deps** |
| `resilience-circuitbreaker-redis` | Distributed `CircuitBreakerStateStore` (Lettuce) |
| `resilience-circuitbreaker-spring` | `@CircuitProtected` AOP, SpEL resource keys, auto-config |
| `examples/*` | Production-style demos — see [examples/README.md](examples/README.md) |

**Extension points** (preferred integration path):

- `CircuitBreakerStateStore` — custom backends (Redis, DB, in-memory)
- `CircuitBreakerConfigRepository` — config source (memory, file, remote)
- `CircuitBreakerEventPublisher` — metrics, logging, webhooks

Add new integrations as **separate modules**, not dependencies in core.

---

## Getting started

### Prerequisites

- JDK **21**
- Maven **3.9+**
- **Docker** (only for Redis integration tests; see [Testing](#testing))

### Build

```bash
mvn test          # unit + contract — default, no external services
mvn clean verify  # same as CI today (unit + contract)
```

See [Testing](#testing) for integration-test profiles.

Run the example:

```bash
mvn -pl examples/spring-boot-example spring-boot:run
```

### Before you open a PR

1. **Open an issue first** for non-trivial work (new module, API change, semantic change).
2. Keep PRs **focused** — one concern per PR.
3. Add **tests** for behavior you add or fix — see [Testing](#testing).
4. Update **README** (and JavaDoc on public API) when behavior or config changes.
5. Follow existing naming and module boundaries.

---

## Contribution types we welcome

### Bug fixes

Include a test that fails before the fix when possible.

### New state stores / integrations

Implement the existing store interface; add a dedicated Maven module; document setup in README.

### Framework adapters

Follow the Spring module pattern: thin adapter, no duplicated state logic.

### Documentation and examples

DRY_RUN calibration walkthroughs, Redis setup, production tuning guides.

---

## Testing

Tests focus on **behavior and contracts**, not coverage padding. External services are used only where the module's value depends on real integration (Redis shared state, Spring wiring).

### Layout

| Runner | Maven goal | What runs |
|--------|------------|-----------|
| **Surefire** | `mvn test` | `*Test.java` tagged `unit` or `contract` |
| **Failsafe** | `mvn verify` + profile | `*IT.java`, `*SpringIT.java`, `*RedisIT.java` |

By default, `mvn test` and `mvn verify` run **unit + contract only**. Integration tests are opt-in via Maven profiles so contributors without Docker can build normally.

### JUnit tags

| Tag | Purpose |
|-----|---------|
| `unit` | Core behavior (state machine, sliding windows, registry, events) |
| `contract` | Config validation and API contracts |
| `integration` | Cross-component tests (marker on IT classes) |
| `redis` | Tests that need a live Redis |
| `spring` | Spring auto-configuration and SpEL resolver |
| `slow` | Reserved for long-running tests (none yet) |

### Commands

```bash
# Default — no Docker, no Spring context
mvn test

# Redis integration (Docker required)
mvn verify -Predis -pl resilience-circuitbreaker-redis -am

# Spring integration
mvn verify -Pspring -pl resilience-circuitbreaker-spring -am

# All tagged tests
mvn verify -Pall-tests
```

Profile shortcuts:

| Profile | Runs |
|---------|------|
| `unit` | `@Tag("unit")` only |
| `contract` | `@Tag("contract")` only |
| `redis` | `@Tag("redis")` ITs |
| `spring` | `@Tag("spring")` ITs |
| `all-tests` | unit + contract + redis + spring + slow |

### Redis integration tests

Redis ITs need **Docker** with the `redis:7-alpine` image available (`docker pull redis:7-alpine`).

Maven starts and stops a disposable container via [`scripts/redis-it.sh`](scripts/redis-it.sh) on port **6380** (configurable with `REDIS_IT_PORT`). Manual control:

```bash
./scripts/redis-it.sh start
mvn verify -Predis -pl resilience-circuitbreaker-redis -am
./scripts/redis-it.sh stop
```

Tests connect to `127.0.0.1:6380` by default (`REDIS_IT_HOST` / `REDIS_IT_PORT` to override).

**What they prove:**

- `RedisSharedStateRedisIT` — OPEN state visible across two registries; tenant isolation; store wraps Redis read failures
- `RedisFailureRedisIT` — connection refused when Redis is unavailable (no container needed)

### Spring integration tests

No Docker. Uses `ApplicationContextRunner` and direct resolver tests:

- `CircuitBreakerAutoConfigurationSpringIT` — `@ConditionalOnMissingBean` preserves user beans
- `SpringExpressionResourceKeyResolverSpringIT` — SpEL `#request.templateId`, `#tenantId`

### CI

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs `mvn clean verify` (unit + contract). Redis and Spring ITs are run locally before release; CI can be extended to run `-Pall-tests` when Docker is available.

### Coverage

JaCoCo reports are generated without coverage gates:

```bash
mvn clean verify jacoco:report
```

Open the aggregated HTML report at [`target/site/jacoco/index.html`](target/site/jacoco/index.html). Per-module reports are also under `{module}/target/site/jacoco/index.html`.

---

## API and release policy

Artifacts are published to **Maven Central** under `com.blackblacktiger`.

- **0.x** — initial public API; minor releases may include breaking changes until `1.0.0`.
- **SemVer** from `1.0.0` — patch (bug fixes), minor (compatible additions), major (breaking changes).

Breaking changes require:

- Migration notes in README / CHANGELOG
- Deprecation period when feasible (after `1.0.0`)
- Clear rationale in the issue/PR

---

## Multi-language support (future)

The **Java library is the reference implementation** for v1. We may add ports in other
languages (Go, Python, Node, etc.) under the same organization or sibling repositories.

### Cross-language contract

Ports should preserve these semantics so operators get consistent behavior:

| Concept | Contract |
|---------|----------|
| Resource key | `{tenantId}:{resourceType}:{resourceId}` (default tenant: `GLOBAL`) |
| States | `CLOSED`, `OPEN`, `HALF_OPEN` |
| Open triggers | Absolute failure count **or** failure rate **or** slow-call rate (after minimum calls) |
| Modes | `LIVE` (enforce) and `DRY_RUN` (observe, never block) |
| Config units | Same meaning as Java (`*Count`, `*InSecs`, `*Percent`, `*InCalls`) |
| Events | Same event types and comparable fields for calibration |

### Proposing a new language port

1. Open an issue using the **Language port** template.
2. Prefer a **spec document** (state transitions + config table) before large code drops.
3. Do **not** copy-paste Java structure blindly — idiomatic APIs are fine; **semantics** must match.
4. Shared Redis key layout and snapshot encoding should stay compatible with `resilience-circuitbreaker-redis` unless the issue explicitly proposes a versioned format change.

---

## Code style (Java)

- Standard Java naming — no `I` prefix on interfaces.
- Prefer immutability for config and snapshots.
- No unnecessary abstractions or factories.
- Match the style of the file you edit.

---

## Security

Do not commit secrets. Report security issues privately via GitHub Security Advisories or by
opening a private contact with the maintainers (see repository settings for security policy).

---

## License

By contributing, you agree that your contributions will be licensed under the
[Apache License 2.0](LICENSE).
