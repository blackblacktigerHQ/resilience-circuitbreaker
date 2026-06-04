# payment-gateway-example

Protects outbound **Stripe charge** calls per tenant. When tenant `acme` exhausts its circuit, tenant `globex` keeps charging — same payment provider, isolated resource keys.

Resource key: `{tenantId}:EXTERNAL_API:stripe.charge`

## Run

Server port: **8082**.

```bash
cd examples/payment-gateway-example
mvn spring-boot:run
```

## Copy-paste: tenant isolation (Stripe failures)

Simulate a payment-provider outage (global simulator — circuits remain per tenant):

```bash
curl -X POST "http://localhost:8082/api/simulator/payments/mode?mode=failing"
```

Open the circuit for tenant `acme` (3 failed charges):

```bash
for i in 1 2 3; do
  curl -s -X POST http://localhost:8082/api/payments/acme/charge \
    -H "Content-Type: application/json" \
    -d '{"amount":49.99,"currency":"USD"}'
  echo
done
```

Circuit open — fallback instead of calling Stripe:

```bash
curl -s -X POST http://localhost:8082/api/payments/acme/charge \
  -H "Content-Type: application/json" \
  -d '{"amount":10.00,"currency":"USD"}'
```

Tenant `globex` stays on its own circuit (still `CLOSED` while `acme` is `OPEN`):

```bash
curl -s -X POST http://localhost:8082/api/payments/globex/charge \
  -H "Content-Type: application/json" \
  -d '{"amount":10.00,"currency":"USD"}'

curl http://localhost:8082/api/circuit-breakers/acme/EXTERNAL_API/stripe.charge
curl http://localhost:8082/api/circuit-breakers/globex/EXTERNAL_API/stripe.charge
```

Expected: `acme` → `"state":"OPEN"`, `globex` → `"state":"CLOSED"`.

Return the simulator to healthy when finished:

```bash
curl -X POST "http://localhost:8082/api/simulator/payments/mode?mode=healthy"
```

## Payment timeouts and slow calls

Stripe latency spikes are modeled with `mode=slow` (2.5s simulated charge). The demo registers `slowCallThresholdInSecs: 1` on `EXTERNAL_API`; repeated slow calls can open the circuit via **slow-call rate**, not only hard failures.

```bash
curl -X POST "http://localhost:8082/api/simulator/payments/mode?mode=slow"

for i in 1 2 3 4; do
  curl -s -X POST http://localhost:8082/api/payments/acme/charge \
    -H "Content-Type: application/json" \
    -d '{"amount":1.00,"currency":"USD"}'
  echo
done

curl http://localhost:8082/api/circuit-breakers/acme/EXTERNAL_API/stripe.charge
```

In production, align `slow-call-threshold-in-secs` with your HTTP client read timeout and Stripe p99 latency.

## Fallback

`PaymentGatewayService` uses `fallbackMethod = "paymentUnavailable"` so OPEN circuits return a degraded response instead of propagating `CircuitBreakerOpenException` (unless you remove the fallback).

```bash
curl -s -X POST http://localhost:8082/api/payments/acme/charge \
  -H "Content-Type: application/json" \
  -d '{"amount":5.00,"currency":"EUR"}'
# → "payment-unavailable:acme:EUR"
```

Map this to a queued capture, alternate PSP, or user-facing “payments temporarily unavailable” message.

## HALF_OPEN recovery

After `openStateDurationInSecs` (30 in the demo), the circuit moves to **HALF_OPEN** and allows probe calls. Successful probes close the circuit; failures re-open it.

```bash
curl -X POST "http://localhost:8082/api/simulator/payments/mode?mode=healthy"
# wait 30+ seconds after acme opened, then:
curl -s -X POST http://localhost:8082/api/payments/acme/charge \
  -H "Content-Type: application/json" \
  -d '{"amount":1.00,"currency":"USD"}'
curl http://localhost:8082/api/circuit-breakers/acme/EXTERNAL_API/stripe.charge
```

## Production tuning

| Concern | Demo | Production guidance |
|--------|------|---------------------|
| Failure threshold | 3 / 3 min calls | Base on error budget; avoid opening on single blips |
| Open duration | 30s | Match Stripe status-page recovery; longer for incident scale |
| Slow-call threshold | 1s | Just under client read timeout |
| Store | In-memory | Use Redis (`redis-shared-state-example`) when multiple pods share traffic |
| Resource type | `EXTERNAL_API` only | Do not invent enum values; use `CUSTOM` + convention if needed |

Configure via `resilience.circuitbreaker.defaults.*` in `application.yml` or `CircuitBreakerConfigRepository` overrides per `ResourceType.EXTERNAL_API`.

## Key files

| File | Role |
|------|------|
| `PaymentGatewayService.java` | `@CircuitProtected` on `stripe.charge`, `tenantId = "#tenantId"`, fallback |
| `PaymentSimulatorService.java` | Global `healthy` / `slow` / `failing` provider behavior |
| `PaymentResourceKeys.java` | Constant `stripe.charge` for annotation + docs |

Requires `<parameters>true</parameters>` in the Maven compiler plugin for SpEL `#tenantId`.

## Verify

```bash
mvn -pl examples/payment-gateway-example test
```
