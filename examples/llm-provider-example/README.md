# llm-provider-example

Protect LLM provider calls with **slow-call rate** thresholds — not only hard failures — and calibrate in **DRY_RUN** before blocking production AI traffic.

## 1. Purpose

Demonstrates tenant-scoped circuit breaking for OpenAI-style generation:

- Resource key: `{tenantId}:EXTERNAL_API:openai.generate`
- **LIVE** `LlmGenerationService` with degraded fallback when OPEN
- **DRY_RUN** `LlmCalibrationService` on the same key for safe threshold tuning

## 2. Why protect LLM providers

LLM APIs are expensive and latency-sensitive. A degraded provider can:

- Burn token budget on timeouts and retries
- Tie up worker threads on multi-second responses
- Cascade latency into your product UI

Circuit breaking stops hammering a sick dependency and returns a controlled degraded response instead.

## 3. Slow-call thresholds (not just failures)

`application.yml` sets a high absolute failure threshold so the demo opens on **slow-call rate**, matching real LLM incidents (timeouts, throttling, overloaded endpoints):

| Setting | Value | Role |
|---------|-------|------|
| `slow-call-threshold-in-secs` | 1 | Calls longer than 1s count as slow |
| `slow-call-rate-threshold-percentage` | 50 | OPEN when half the window is slow |
| `minimum-number-of-calls` | 4 | Need at least 4 samples |
| `failure-count-threshold` | 100 | Failures alone do not open first |

Simulator **SLOW** mode sleeps **2500ms** per call (above the 1s threshold).

## 4. Prerequisites

- Java 21
- Maven 3.9+

## 5. Run

Server port: **8083**.

```bash
cd examples/llm-provider-example
mvn spring-boot:run
```

Or from the repo root:

```bash
mvn -pl examples/llm-provider-example spring-boot:run
```

## 6. Configuration

See `src/main/resources/application.yml` for the slow-call-focused defaults. Tenant isolation comes from `tenantId = "#tenantId"` on `@CircuitProtected` (requires `-parameters` in `pom.xml`).

## 7. API endpoints

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/llm/{tenantId}/generate` | LIVE generation (`{"prompt":"..."}`) |
| `POST` | `/api/llm/{tenantId}/generate/calibrate` | DRY_RUN calibration (same body) |
| `POST` | `/api/simulator/llm/mode?mode=healthy\|slow\|failing` | Control simulated provider |
| `GET` | `/api/circuit-breakers/{tenantId}/{resourceType}/{resourceId}` | Circuit state |

## 8. LIVE generation and fallback

```bash
curl -X POST http://localhost:8083/api/simulator/llm/mode?mode=healthy

curl -X POST http://localhost:8083/api/llm/acme/generate \
  -H "Content-Type: application/json" \
  -d '{"prompt":"Summarize Q3 revenue"}'
```

When the circuit is OPEN, `LlmGenerationService` returns a cached-style fallback (`fallback:degraded-llm:...`) instead of calling the provider.

## 9. DRY_RUN calibration before blocking AI traffic

Use calibration to observe OPEN transitions and `DRY_RUN_WOULD_BLOCK` events without rejecting calls:

```bash
curl -X POST http://localhost:8083/api/simulator/llm/mode?mode=slow

for i in 1 2 3 4; do
  curl -s -X POST http://localhost:8083/api/llm/acme/generate/calibrate \
    -H "Content-Type: application/json" \
    -d '{"prompt":"calibration run '"$i"'"}'
  echo
done

curl http://localhost:8083/api/circuit-breakers/acme/EXTERNAL_API/openai.generate
```

Watch logs for `circuit-breaker calibration` (see [docs/DRY_RUN.md](../../docs/DRY_RUN.md)). Switch `LlmGenerationService` to LIVE once thresholds look right.

## 10. Proof: curl slow-call OPEN (LIVE)

```bash
curl -X POST http://localhost:8083/api/simulator/llm/mode?mode=slow

for i in 1 2 3 4; do
  curl -s -X POST http://localhost:8083/api/llm/acme/generate \
    -H "Content-Type: application/json" \
    -d '{"prompt":"slow proof '"$i"'"}'
  echo
done
```

Expect `OPEN` (slow-call rate ≥ 50% after 4 calls at 2.5s each):

```bash
curl http://localhost:8083/api/circuit-breakers/acme/EXTERNAL_API/openai.generate
```

Next LIVE call uses fallback (no 503):

```bash
curl -s -X POST http://localhost:8083/api/llm/acme/generate \
  -H "Content-Type: application/json" \
  -d '{"prompt":"after open"}'
```

Reset simulator:

```bash
curl -X POST http://localhost:8083/api/simulator/llm/mode?mode=healthy
```

### Key files

| File | Role |
|------|------|
| `LlmGenerationService.java` | LIVE + `generateFallback` |
| `LlmCalibrationService.java` | DRY_RUN on same resource key |
| `SimulatedLlmClient.java` | `healthy` / `slow` (2500ms) / `failing` |
