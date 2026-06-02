# DRY_RUN mode

DRY_RUN lets you **observe real production traffic and tune thresholds** without blocking calls. State still transitions (CLOSED → OPEN → HALF_OPEN → CLOSED); only call rejection is skipped.

## Why DRY_RUN exists

Opening a circuit in LIVE mode affects customers immediately. In multi-tenant platforms, thresholds that are too aggressive can block healthy traffic; thresholds that are too lenient leave you exposed to pileups.

DRY_RUN answers: *“What would have happened if this circuit were LIVE?”* without the blast radius.

Use it to:

- Measure how often the circuit would open (`DRY_RUN_WOULD_BLOCK` events)
- Inspect failure counts, rates, and slow-call patterns at OPEN transitions
- Set `openStateDurationInSecs`, `halfOpenMaxCallsCount`, and rate thresholds from observed data

## How it works

| Aspect | LIVE | DRY_RUN |
|--------|------|---------|
| State transitions | Yes | Yes |
| Failure / slow-call recording | Yes | Yes |
| Blocking when OPEN | Yes | No |
| Calibration events | Standard + blocked | + `DRY_RUN_WOULD_BLOCK` |

`@CircuitProtected(mode = DRY_RUN)` overrides mode for that method only. The underlying circuit is still keyed by resource — all callers sharing the same `ResourceKey` share state.

## Safe rollout workflow

1. **Deploy with DRY_RUN** — globally in config or per method:

```java
@CircuitProtected(
        resourceType = ResourceType.EXTERNAL_API,
        resourceId = "email.send",
        mode = CircuitBreakerMode.DRY_RUN)
public String sendEmail(String message) {
    return emailClient.send(message);
}
```

2. **Run representative traffic** for the dependency (include peak and failure scenarios).

3. **Collect calibration logs** — search for `circuit-breaker calibration` from `LoggingCircuitBreakerEventPublisher`.

4. **Tune config** from observations (see table below).

5. **Switch to LIVE** — per method or via config repository override once thresholds look right.

6. **Monitor** blocked calls and OPEN count after going LIVE.

### Try it with the example app

```bash
cd examples/spring-boot-example
docker compose up -d
mvn spring-boot:run
```

```bash
# Simulate downstream failures
curl -X POST "http://localhost:8080/api/demo/simulate-failures?enabled=true"

# DRY_RUN email — state transitions, no blocking
curl -X POST http://localhost:8080/api/email/messages \
  -H "Content-Type: application/json" -d '{"message":"hello"}'

# Inspect state
curl http://localhost:8080/api/circuit-breakers/GLOBAL/EXTERNAL_API/email.send/state
```

Compare with LIVE Slack (`POST /api/slack/messages`), which returns a fallback once the circuit opens.

## Log events to watch

| Event | Use it to tune |
|-------|----------------|
| `STATE_CHANGED` → `OPEN` | `failureCountThreshold`, rate thresholds, `minimumNumberOfCalls` |
| `DRY_RUN_WOULD_BLOCK` | Volume of calls that LIVE would block |
| `SLOW_CALL` + `durationMs` | `slowCallThresholdInSecs` |
| `STATE_CHANGED` `OPEN` → `HALF_OPEN` | `openStateDurationInSecs` |
| `HALF_OPEN_TRIAL_*` | `halfOpenMaxCallsCount`, `halfOpenSuccessThresholdCount` |

Example log line (abbreviated):

```text
circuit-breaker calibration type=STATE_CHANGED resource=GLOBAL:EXTERNAL_API:email.send mode=DRY_RUN
  oldState=CLOSED newState=OPEN reason=Failure threshold reached
  failureCount=3 totalCallCount=3 failureRate=100.0
  metadata={config.failureCountThreshold=3, config.openStateDurationInSecs=30, ...}
```

## Mapping observations to config

| Observation | Suggested config |
|-------------|------------------|
| `failureCount` at absolute open | `failureCountThreshold` |
| `totalCallCount` at rate-based open | `minimumNumberOfCalls` |
| `failureRate` at rate-based open | `failureRateThresholdPercentage` |
| `durationMs` on `SLOW_CALL` | `slowCallThresholdInSecs` |
| `slowCallRate` at slow-rate open | `slowCallRateThresholdPercentage` |
| Time in OPEN before HALF_OPEN | `openStateDurationInSecs` |
| Trial calls in HALF_OPEN | `halfOpenMaxCallsCount` |
| Successes before CLOSED | `halfOpenSuccessThresholdCount` |
| Count of `DRY_RUN_WOULD_BLOCK` | Confirm LIVE would not block too often |

## Pitfalls

- **Shared resource key** — DRY_RUN and LIVE callers on the same key share state. Mixing modes is fine for calibration, but understand that OPEN in DRY_RUN affects LIVE callers once you switch.
- **DRY_RUN is not a load test** — it records real outcomes; ensure traffic is representative.
- **Event publishing** — failures in the publisher never break the business call; confirm your observability pipeline receives calibration events.

See [ARCHITECTURE.md](ARCHITECTURE.md) for state machine details and [README.md](../README.md) for default config values.
