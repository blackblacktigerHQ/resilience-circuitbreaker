# workflow-retry-example

Production-style **workflow / automation retry-storm protection** with per-tenant, per-workflow circuit isolation, LIVE enforcement with deferred-retry fallback, and a global external-tool simulator.

## 1. Retry storms and why workflow-level circuits matter

When an external tool API is down, workflow engines often **retry every failed step** across many workflow instances. Without a circuit:

- Each retry hammers the already-failing dependency.
- Queue depth grows; workers stay busy on doomed calls.
- One bad integration can starve healthy workflows on the same tenant.

This example keys circuits on **`{tenantId}` + `workflow.{workflowId}`** so a failing onboarding automation does not open the circuit for invoice sync on the same tenant, and `acme` failures do not affect `globex`.

| Component | Role |
|-----------|------|
| `WorkflowExecutionService` | LIVE step execution — opens circuit, invokes `workflowDeferred` fallback |
| `WorkflowToolSimulatorService` | Global external tool mode: `healthy`, `slow` (2.5s), `failing` |
| `CircuitBreakerStatusController` | Inspect state and effective config mode |

Outbound integrations use `EXTERNAL_API` (see `WorkflowResourceKeys.TYPE`). There is no `WORKFLOW` resource type in the library.

## 2. Resource key format

Canonical key: `{tenantId}:EXTERNAL_API:workflow.{workflowId}`

Examples:

| Tenant | Workflow | Canonical key |
|--------|----------|-----------------|
| `acme` | `onboarding` | `acme:EXTERNAL_API:workflow.onboarding` |
| `acme` | `invoice-sync` | `acme:EXTERNAL_API:workflow.invoice-sync` |
| `globex` | `onboarding` | `globex:EXTERNAL_API:workflow.onboarding` |

SpEL on `WorkflowExecutionService`:

- `tenantId = "#tenantId"`
- `resourceId = "'workflow.' + #workflowId"`

Requires Maven `<parameters>true</parameters>` for runtime parameter names.

Constants: `WorkflowResourceKeys` (`TENANT_ACME`, `WORKFLOW_ONBOARDING`, etc.).

## 3. Configuration

**YAML** (`application.yml`) — fast demo thresholds tuned for retry-storm demos:

```yaml
resilience.circuitbreaker.defaults:
  failure-count-threshold: 3
  minimum-number-of-calls: 3
  open-state-duration-in-secs: 15
  half-open-max-calls-count: 2
  half-open-success-threshold-count: 2
```

**Programmatic** (`DemoCircuitBreakerConfiguration`) — same values via `InMemoryCircuitBreakerConfigRepository.registerTypeOverride(EXTERNAL_API, ...)`.

## 4. HALF_OPEN tuning

After OPEN, the circuit waits `open-state-duration-in-secs` (15s in this demo), then allows a **limited number of trial calls** in HALF_OPEN:

| Setting | Demo value | Effect |
|---------|------------|--------|
| `half-open-max-calls-count` | 2 | At most two probe calls while HALF_OPEN |
| `half-open-success-threshold-count` | 2 | Both probes must succeed to return to CLOSED |
| `open-state-duration-in-secs` | 15 | How long OPEN blocks before HALF_OPEN probes |

**Production guidance:**

- Keep `half-open-max-calls-count` low so recovery probes do not recreate a retry storm.
- Set `half-open-success-threshold-count` ≤ `half-open-max-calls-count`.
- Align `open-state-duration-in-secs` with your workflow scheduler’s minimum backoff (avoid probing faster than the dependency can recover).

Watch logs for `STATE_CHANGED` → `HALF_OPEN` and `HALF_OPEN_TRIAL_ALLOWED` / `HALF_OPEN_TRIAL_REJECTED`.

## 5. Circuit breaker + application retry interaction

Typical layering:

1. **Application retry** (workflow engine, message consumer) — retries a failed step with backoff.
2. **Circuit breaker** (this library) — stops calling a failing dependency once the failure window is exceeded.
3. **Fallback** (`workflowDeferred`) — enqueues work for later instead of burning retries immediately.

**Without a circuit:** 100 workflow instances × 5 retries = 500 calls to a dead API.

**With a circuit:** After 3 failures on `acme:EXTERNAL_API:workflow.onboarding`, further LIVE runs return `deferred-retry:...` via fallback — workers stop hammering the tool until OPEN expires and HALF_OPEN probes succeed.

**Important:** Retries that **still invoke** the protected method count toward failure thresholds. Coordinate:

- Stop retrying once fallback returns (treat `deferred-retry` as terminal for this attempt).
- Use the same resource key in your worker and in `@CircuitProtected` SpEL.
- Prefer **exponential backoff** at the scheduler level; the circuit adds a hard stop across all instances sharing the key.

## 6. Run

Server port: **8085**.

```bash
cd examples/workflow-retry-example
mvn spring-boot:run
```

Verify health:

```bash
curl http://localhost:8085/actuator/health
```

## 7. Copy-paste curl sequence (retry storm → circuit OPEN → fallback)

### 7a. Simulate failing external tool (global)

```bash
curl -X POST "http://localhost:8085/api/simulator/workflows/tool-mode?mode=failing"
```

Three failing runs open the circuit for `acme` / `onboarding` (threshold 3):

```bash
for i in 1 2 3; do
  curl -s -X POST "http://localhost:8085/api/workflows/acme/onboarding/run" \
    -H "Content-Type: application/json" \
    -d '{"payload":"step-1"}'
  echo
done
```

Fourth run — circuit OPEN, `workflowDeferred` fallback (retry storm stopped at the boundary):

```bash
curl -s -X POST "http://localhost:8085/api/workflows/acme/onboarding/run" \
  -H "Content-Type: application/json" \
  -d '{"payload":"step-1"}'
```

Inspect circuit (`resourceId` includes the `workflow.` prefix):

```bash
curl -s "http://localhost:8085/api/circuit-breakers/acme/EXTERNAL_API/workflow.onboarding"
```

### 7b. Optional body omitted

```bash
curl -s -X POST "http://localhost:8085/api/workflows/acme/onboarding/run"
```

### 7c. Noisy neighbor — same tenant, different workflow

Reset tool to healthy; onboarding circuit stays OPEN:

```bash
curl -X POST "http://localhost:8085/api/simulator/workflows/tool-mode?mode=healthy"

curl -s -X POST "http://localhost:8085/api/workflows/acme/invoice-sync/run" \
  -H "Content-Type: application/json" \
  -d '{"payload":"sync-step"}'

curl -s "http://localhost:8085/api/circuit-breakers/acme/EXTERNAL_API/workflow.invoice-sync"
curl -s "http://localhost:8085/api/circuit-breakers/acme/EXTERNAL_API/workflow.onboarding"
```

### 7d. Noisy neighbor — acme vs globex

```bash
curl -s -X POST "http://localhost:8085/api/workflows/globex/onboarding/run" \
  -H "Content-Type: application/json" \
  -d '{"payload":"globex-step"}'

curl -s "http://localhost:8085/api/circuit-breakers/globex/EXTERNAL_API/workflow.onboarding"
curl -s "http://localhost:8085/api/circuit-breakers/acme/EXTERNAL_API/workflow.onboarding"
```

### 7e. HALF_OPEN recovery (after 15s OPEN window)

```bash
curl -X POST "http://localhost:8085/api/simulator/workflows/tool-mode?mode=healthy"
sleep 16

for i in 1 2; do
  curl -s -X POST "http://localhost:8085/api/workflows/acme/onboarding/run" \
    -H "Content-Type: application/json" \
    -d '{"payload":"probe"}'
  echo
done

curl -s "http://localhost:8085/api/circuit-breakers/acme/EXTERNAL_API/workflow.onboarding"
```

### 7f. Slow tool (optional)

```bash
curl -X POST "http://localhost:8085/api/simulator/workflows/tool-mode?mode=slow"

curl -s -X POST "http://localhost:8085/api/workflows/acme/onboarding/run" \
  -H "Content-Type: application/json" \
  -d '{"payload":"slow-step"}'
```

Simulator sleeps **2500 ms** per slow invocation.

## 8. Expected output

| Step | Typical response |
|------|------------------|
| Healthy run | `{"result":"workflow-step-ok:acme/onboarding:step-1","resourceKey":"acme:EXTERNAL_API:workflow.onboarding","mode":"LIVE"}` |
| After circuit OPEN (4th failing run) | `{"result":"deferred-retry:acme/onboarding:step-1",...}` |
| Circuit status | `{"tenantId":"acme","resourceType":"EXTERNAL_API","resourceId":"workflow.onboarding","canonicalKey":"acme:EXTERNAL_API:workflow.onboarding","state":"OPEN","mode":"LIVE"}` |
| Simulator mode | `{"scope":"global-external-tool","mode":"failing"}` |

## 9. Observe

- **REST:** `GET /api/circuit-breakers/{tenantId}/EXTERNAL_API/workflow.{workflowId}`
- **Actuator:** `GET /actuator/health`, `GET /actuator/metrics`
- **Logs:** `STATE_CHANGED`, `FAILURE`, `HALF_OPEN_TRIAL_ALLOWED`, `HALF_OPEN_TRIAL_REJECTED`

## 10. Cleanup

```bash
# Stop the app (Ctrl+C), then:
mvn -f examples/workflow-retry-example clean
```

## Key files

| File | Purpose |
|------|---------|
| `WorkflowExecutionService.java` | LIVE + `workflowDeferred` fallback |
| `WorkflowToolSimulatorService.java` | Global healthy / slow / failing tool |
| `WorkflowResourceKeys.java` | `workflow.{workflowId}` canonical keys |
| `DemoCircuitBreakerConfiguration.java` | Fast `EXTERNAL_API` type override + HALF_OPEN demo tuning |
