# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.1] - Unreleased

### Changed

- Micrometer counters use tags `tenantId`, `resourceType`, `resourceId`, `state`, and `mode`; `circuitbreaker.state.changed` replaces `circuitbreaker.state.transitions`.
- README, ARCHITECTURE, and REDIS docs expanded for Redis availability, config precedence, SpEL `-parameters`, and observability.

### Added

- Redis outage behavior documentation (startup vs runtime, readiness, fail-open/fail-closed guidance).
- Config builder and repository precedence Javadocs.
- Unit tests for config repository precedence and Micrometer event metrics.

## [0.1.0] - TBD

Initial public release.

### Added

- **Core** — resource-level circuit breaker (`CircuitBreaker`, `DefaultCircuitBreakerRegistry`).
- **States** — `CLOSED`, `OPEN`, `HALF_OPEN` with configurable thresholds and timeouts.
- **Sliding windows** — count-based and time-based failure/slow-call rate metrics while `CLOSED`.
- **Transition policy** — internal `CircuitBreakerTransitionPolicy` with absolute failure count, failure rate, slow-call count, and slow-call rate rules.
- **Modes** — `LIVE` (enforce) and `DRY_RUN` (observe, never block) for threshold calibration.
- **Pluggable stores** — in-memory and Redis (`CircuitBreakerStateStore`) with optimistic locking.
- **Events** — `CircuitBreakerEventPublisher` hook for logging, metrics, and custom integrations.
- **Spring Boot** — `@CircuitProtected` AOP, SpEL resource keys, auto-configuration, Actuator health and Micrometer metrics.
- **Starter** — `resilience-circuitbreaker-spring-boot-starter` for one-dependency setup.
- **Example** — Spring Boot demo with Redis docker-compose.

### Modules

| Artifact | Description |
|----------|-------------|
| `resilience-circuitbreaker-core` | Framework-agnostic core |
| `resilience-circuitbreaker-redis` | Redis state store |
| `resilience-circuitbreaker-spring` | Spring integration |
| `resilience-circuitbreaker-spring-boot-starter` | Spring Boot starter |

[Unreleased]: https://github.com/blackblacktigerHQ/resilience-circuitbreaker/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/blackblacktigerHQ/resilience-circuitbreaker/releases/tag/v0.1.0
