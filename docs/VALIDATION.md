# External validation

v0.1.1 was validated against the external **resilience-circuitbreaker-testbed** — a black-box harness that exercises the library through its public APIs without depending on internal implementation details.

Results and covered scenarios are summarized below. See [Scope](#scope) for what was exercised.

## Results (v0.1.1)

| Suite | Result |
|-------|--------|
| Unit tests | 3/3 passing |
| Integration tests | 10/10 passing |
| **All tests** | **12/12 passing** |

## Validated scenarios

| Scenario | What was exercised |
|----------|-------------------|
| LIVE mode — open / half-open / close | State transitions under failure and recovery; blocking when OPEN |
| DRY_RUN mode calibration | State transitions without call blocking; calibration events |
| Tenant isolation | Separate circuit state per tenant for the same resource id |
| Resource isolation | Separate circuits for distinct resource keys |
| Redis shared state across JVMs | Multiple processes observe the same OPEN/CLOSED state per key |
| Redis outage behavior | Store failures surface as `CircuitBreakerStoreException`; no silent fallback |
| Slow-call threshold behavior | Slow-call rate and count rules while CLOSED |
| Type-level configuration override | `ResourceType` override precedence via config repository |

## Scope

- Validation runs against released library artifacts and documented configuration paths (Spring Boot, Redis store, in-memory store).
- The testbed is maintained separately; detailed run logs and scenario definitions live in that repository.
- In-repo tests (`mvn test`, Redis/Spring IT profiles) cover additional unit and integration behavior beyond this black-box suite.

## Reproduce locally

In-repo test commands:

```bash
mvn test
mvn verify -Predis -pl resilience-circuitbreaker-redis -am
mvn verify -Pspring -pl resilience-circuitbreaker-spring -am
```

For the full external black-box suite, follow the instructions in the testbed repository.
