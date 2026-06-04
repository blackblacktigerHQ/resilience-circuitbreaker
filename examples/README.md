# Examples

Production-style Spring Boot examples for [resilience-circuitbreaker](https://github.com/blackblacktigerHQ/resilience-circuitbreaker). Each module is **self-contained** and copy-paste friendly — copy the module into your repo or follow the README curl sequences.

Artifacts: `com.blackblacktiger:resilience-circuitbreaker-spring-boot-starter:0.1.1` (Maven Central).

## Catalog

| Example | Problem | Demonstrates |
|---------|---------|--------------|
| [spring-boot-example](spring-boot-example) | Getting started | LIVE + fallback, DRY_RUN calibration, programmatic API |
| [webhook-delivery-example](webhook-delivery-example) | Noisy-neighbor webhooks | Per-tenant + per-endpoint isolation, DRY_RUN calibration |
| [payment-gateway-example](payment-gateway-example) | Payment provider outages | Tenant-scoped `stripe.charge`, fallback, HALF_OPEN recovery |
| [llm-provider-example](llm-provider-example) | LLM latency and cost | Slow-call rate opening, DRY_RUN before blocking AI traffic |
| [search-query-example](search-query-example) | Expensive search queries | Per-tenant query-category circuits (`basic` vs `expensive`) |
| [workflow-retry-example](workflow-retry-example) | Workflow retry storms | Tenant + workflowId circuits, defer fallback |
| [redis-shared-state-example](redis-shared-state-example) | Multi-replica deployments | Shared OPEN state across JVMs via Redis |

## ResourceType note

The library provides `EXTERNAL_API`, `SDK_INVOCATION`, and `CUSTOM`. All examples use **`EXTERNAL_API`** for outbound integrations (webhooks, payments, LLM, search, workflows). There is no separate `WEBHOOK` enum — use a descriptive `resourceId` instead (for example `billing-events`, `stripe.charge`).

## Common pattern

Every production example includes:

- `@CircuitProtected` service with tenant + resource scoping
- Simulator endpoint (`healthy` / `slow` / `failing`)
- `GET /api/circuit-breakers/{tenantId}/{resourceType}/{resourceId}` — state + mode
- Fallback method (where LIVE blocking applies)
- `application.yml` with explained thresholds
- Smoke test (`contextLoads`)
- README with curl walkthrough and production notes

Enable `<parameters>true</parameters>` when using SpEL parameter names (`#tenantId`, `#endpointId`).

## Default ports

Each example uses a **unique port** so you can run one while another (or your own app on 8080) is already listening:

| Example | Port |
|---------|------|
| spring-boot-example | 8080 |
| webhook-delivery-example | 8081 |
| payment-gateway-example | 8082 |
| llm-provider-example | 8083 |
| search-query-example | 8084 |
| workflow-retry-example | 8085 |
| redis-shared-state-example | 8086 (second instance: 8087) |

Override any time:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=9090
```

## Quick start

```bash
# Baseline — no Docker
mvn -pl examples/spring-boot-example spring-boot:run

# Webhook noisy-neighbor demo
mvn -pl examples/webhook-delivery-example spring-boot:run

# Redis shared state — Docker required
cd examples/redis-shared-state-example && docker compose up -d
mvn spring-boot:run
```

## Run all example tests

```bash
mvn -pl examples -am test
```

## Production checklist (all examples)

- Set HTTP client **timeouts** on outbound calls
- Avoid **unbounded retries** — combine with circuit breaker + jittered backoff
- Tune **HALF_OPEN** trial counts for your dependency recovery time
- Start new integrations in **DRY_RUN**; calibrate thresholds on real traffic
- Observe **events**, Micrometer metrics, and logs before going LIVE
- Use **Redis** (`store-type: redis`) when running multiple replicas

## Copy into your project

1. Copy an example directory (or key files: service, config, controller).
2. Replace simulator clients with your real HTTP/SDK clients.
3. Set `resourceId` to your dependency name (literal or SpEL).
4. Register overrides in `CircuitBreakerConfigRepository` for per-tenant tuning if needed.
5. Add `resilience-circuitbreaker-redis` and `store-type: redis` for multi-instance deployments.
