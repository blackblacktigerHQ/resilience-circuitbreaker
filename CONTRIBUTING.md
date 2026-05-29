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
| `examples/spring-boot-example` | Runnable demo (LIVE + DRY_RUN) |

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

### Build

```bash
mvn clean verify
```

Run the example:

```bash
mvn -pl examples/spring-boot-example spring-boot:run
```

### Before you open a PR

1. **Open an issue first** for non-trivial work (new module, API change, semantic change).
2. Keep PRs **focused** — one concern per PR.
3. Add **tests** for behavior you add or fix (core module tests are a priority for the project).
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

### Tests

The project needs a solid test foundation — contributions here are especially valuable.

---

## API and release policy

Artifacts are published to **Maven Central** under `com.blackblacktiger`.

- **SemVer** after `1.0.0`.
- **Patch** — bug fixes, internal changes, docs.
- **Minor** — backward-compatible API additions.
- **Major** — breaking public API or materially different breaker semantics.

Breaking changes require:

- Migration notes in README / CHANGELOG
- Deprecation period when feasible
- Clear rationale in the issue/PR

Config field renames (for example `failureThreshold` → `failureThresholdCount`) are **breaking** for public API.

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
