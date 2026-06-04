# webhook-delivery-example

Production-style outbound webhook delivery with **per-tenant, per-endpoint** circuit isolation, **LIVE** enforcement with fallback, **DRY_RUN** calibration, and a per-endpoint downstream simulator.

## 1. What this example demonstrates

A SaaS webhook platform delivers events to subscriber URLs. Each delivery is protected by a circuit keyed on **tenant + endpoint**, so one bad subscriber does not degrade delivery for other tenants or other endpoints on the same tenant.

| Component | Role |
|-----------|------|
| `WebhookDeliveryService` | LIVE delivery — opens circuit, blocks calls, invokes `deliveryFallback` |
| `WebhookCalibrationService` | DRY_RUN on the **same** resource key — records outcomes, never blocks |
| `WebhookSimulatorService` | Per-`endpointId` mode: `healthy`, `slow` (2.5s), `failing` |
| `CircuitBreakerStatusController` | Inspect state and effective config mode |

There is **no** `WEBHOOK` resource type in the library. Outbound HTTP integrations use `EXTERNAL_API` (see `WebhookResourceKeys.TYPE`).

## 2. Why resource-level circuits for webhooks

- **Noisy neighbor (tenant):** `acme` billing webhooks failing must not open the circuit for `globex`.
- **Noisy neighbor (endpoint):** `acme` / `billing-events` failing must not open `acme` / `user-signups`.
- **Safe rollout:** Run `POST .../deliver/calibrate` in DRY_RUN to tune thresholds before LIVE blocks customer traffic. See [docs/DRY_RUN.md](../../docs/DRY_RUN.md).

## 3. Resource key format

Canonical key: `{tenantId}:EXTERNAL_API:{endpointId}`

Examples:

| Tenant | Endpoint | Canonical key |
|--------|----------|-----------------|
| `acme` | `billing-events` | `acme:EXTERNAL_API:billing-events` |
| `acme` | `user-signups` | `acme:EXTERNAL_API:user-signups` |
| `globex` | `billing-events` | `globex:EXTERNAL_API:billing-events` |

Constants: `WebhookResourceKeys` (`TENANT_ACME`, `ENDPOINT_BILLING_EVENTS`, etc.).

SpEL on `WebhookDeliveryService`: `tenantId = "#tenantId"`, `resourceId = "#endpointId"` — requires Maven `<parameters>true</parameters>`.

## 4. Configuration

**YAML** (`application.yml`) — fast demo thresholds for all circuits:

```yaml
resilience.circuitbreaker.defaults:
  failure-count-threshold: 3
  minimum-number-of-calls: 3
  open-state-duration-in-secs: 30
```

**Programmatic** (`CircuitBreakerDemoConfiguration`) — same thresholds via `InMemoryCircuitBreakerConfigRepository.registerTypeOverride(EXTERNAL_API, ...)`.

**Redis (optional)** — shared state across pods:

```bash
docker compose up -d
mvn spring-boot:run -Predis -Dspring-boot.run.profiles=redis
```

Uses `application-redis.yml` and `resilience-circuitbreaker-redis` (Maven profile `redis`).

## 5. Run

Server port: **8081** (see [examples/README.md](../README.md#default-ports) for all examples).

In-memory (default):

```bash
cd examples/webhook-delivery-example
mvn spring-boot:run
```

Verify health:

```bash
curl http://localhost:8081/actuator/health
```

## 6. Copy-paste curl sequence

### 6a. Open circuit for acme / billing-events (LIVE + fallback)

Point the simulator at failures for the billing endpoint:

```bash
curl -X POST "http://localhost:8081/api/simulator/webhook/billing-events/mode?mode=failing"
```

Three failing deliveries open the circuit (threshold 3):

```bash
for i in 1 2 3; do
  curl -s -X POST "http://localhost:8081/api/webhooks/acme/billing-events/deliver" \
    -H "Content-Type: application/json" \
    -d '{"payload":"invoice.paid"}'
  echo
done
```

Fourth call — circuit OPEN, fallback queues delivery:

```bash
curl -s -X POST "http://localhost:8081/api/webhooks/acme/billing-events/deliver" \
  -H "Content-Type: application/json" \
  -d '{"payload":"invoice.paid"}'
```

Inspect circuit:

```bash
curl -s "http://localhost:8081/api/circuit-breakers/acme/EXTERNAL_API/billing-events"
```

### 6b. Noisy neighbor — same tenant, different endpoint

Reset simulator for signups; billing circuit stays OPEN:

```bash
curl -X POST "http://localhost:8081/api/simulator/webhook/user-signups/mode?mode=healthy"

curl -s -X POST "http://localhost:8081/api/webhooks/acme/user-signups/deliver" \
  -H "Content-Type: application/json" \
  -d '{"payload":"user.created"}'

curl -s "http://localhost:8081/api/circuit-breakers/acme/EXTERNAL_API/user-signups"
curl -s "http://localhost:8081/api/circuit-breakers/acme/EXTERNAL_API/billing-events"
```

### 6c. Noisy neighbor — acme vs globex

`globex` uses the same endpoint id but a **different tenant** circuit:

```bash
curl -X POST "http://localhost:8081/api/simulator/webhook/billing-events/mode?mode=healthy"

curl -s -X POST "http://localhost:8081/api/webhooks/globex/billing-events/deliver" \
  -H "Content-Type: application/json" \
  -d '{"payload":"order.shipped"}'

curl -s "http://localhost:8081/api/circuit-breakers/globex/EXTERNAL_API/billing-events"
curl -s "http://localhost:8081/api/circuit-breakers/acme/EXTERNAL_API/billing-events"
```

### 6d. DRY_RUN calibration (same resource key, never blocks)

With billing still failing, calibration records state transitions without blocking:

```bash
curl -X POST "http://localhost:8081/api/simulator/webhook/billing-events/mode?mode=failing"

for i in 1 2 3 4; do
  curl -s -X POST "http://localhost:8081/api/webhooks/acme/billing-events/deliver/calibrate" \
    -H "Content-Type: application/json" \
    -d '{"payload":"calibration.probe"}'
  echo
done

curl -s "http://localhost:8081/api/circuit-breakers/acme/EXTERNAL_API/billing-events"
```

Search logs for `DRY_RUN_WOULD_BLOCK` and `circuit-breaker calibration` after calibration traffic.

### 6e. Slow endpoint (optional)

```bash
curl -X POST "http://localhost:8081/api/simulator/webhook/billing-events/mode?mode=slow"

curl -s -X POST "http://localhost:8081/api/webhooks/acme/billing-events/deliver" \
  -H "Content-Type: application/json" \
  -d '{"payload":"slow.probe"}'
```

Simulator sleeps **2500 ms** per slow delivery.

## 7. Expected output

| Step | Typical response |
|------|------------------|
| Healthy deliver | `{"result":"webhook-delivered:billing-events:invoice.paid","resourceKey":"acme:EXTERNAL_API:billing-events","mode":"LIVE"}` |
| After circuit OPEN (no fallback configured on block path*) | HTTP **503** `{"error":"CIRCUIT_OPEN",...}` **or** fallback if OPEN + failure path uses fallback |
| With fallback (4th failing deliver after OPEN) | `{"result":"queued-for-retry:acme/billing-events:invoice.paid",...}` |
| Calibrate | `"mode":"DRY_RUN"` — always returns a `result` string even when state is OPEN |
| Circuit status | `{"tenantId":"acme","resourceType":"EXTERNAL_API","resourceId":"billing-events","canonicalKey":"acme:EXTERNAL_API:billing-events","state":"OPEN","mode":"LIVE"}` |
| Simulator mode | `{"endpointId":"billing-events","mode":"failing"}` |

\*This example configures `fallbackMethod` on LIVE delivery; when the circuit is OPEN, the aspect invokes `deliveryFallback` instead of throwing. Remove fallback in your app if you prefer HTTP 503 via `CircuitBreakerOpenException`.

## 8. Observe

- **REST:** `GET /api/circuit-breakers/{tenantId}/EXTERNAL_API/{endpointId}`
- **Actuator:** `GET /actuator/health`, `GET /actuator/metrics`
- **Logs:** `STATE_CHANGED`, `FAILURE`, `DRY_RUN_WOULD_BLOCK` (calibration), `SLOW_CALL` (slow mode with slow-rate config)
- **Redis (profile):** `redis-cli HGETALL cb:acme:EXTERNAL_API:billing-events:state`

## 9. Production notes

- Use **`EXTERNAL_API`** (or another `ResourceType` that matches your taxonomy) — not a custom enum value.
- Key circuits by **`{tenantId}:{endpointId}`** (or include environment prefix in `endpointId` if needed).
- Run new endpoints in **DRY_RUN** (`/deliver/calibrate` or `@CircuitProtected(mode = DRY_RUN)`) before LIVE.
- Persist circuits with **Redis** when multiple delivery workers share state (`-Predis` + `spring.profiles.active=redis`).
- Return **503** for synchronous API paths without fallback; use **queue/retry fallback** for async webhook workers.
- Keep `-parameters` on the compiler for SpEL parameter names.

## 10. Cleanup

```bash
# Stop the app (Ctrl+C), then:
docker compose down   # if Redis was started

# Optional: clear local Maven artifacts for this module only
mvn -f examples/webhook-delivery-example clean
```

## Key files

| File | Purpose |
|------|---------|
| `WebhookDeliveryService.java` | LIVE + `deliveryFallback` |
| `WebhookCalibrationService.java` | DRY_RUN calibration |
| `WebhookSimulatorService.java` | Per-endpoint healthy / slow / failing |
| `CircuitBreakerDemoConfiguration.java` | Fast `EXTERNAL_API` type override |
