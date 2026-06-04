# spring-boot-example

Minimal Spring Boot starter — **LIVE** circuit with fallback, **DRY_RUN** calibration, and programmatic API. In-memory store (single JVM).

## Run

Server port: **8080**.

```bash
cd examples/spring-boot-example
mvn spring-boot:run
```

## Copy-paste walkthrough

Enable simulated downstream failures:

```bash
curl -X POST "http://localhost:8080/api/demo/simulate-failures?enabled=true"
```

**LIVE** — circuit opens and fallback is returned:

```bash
curl -X POST http://localhost:8080/api/slack/messages \
  -H "Content-Type: application/json" \
  -d '{"message":"hello"}'
```

Repeat until you see `fallback:slack-unavailable:hello`. Check state:

```bash
curl http://localhost:8080/api/circuit-breakers/GLOBAL/EXTERNAL_API/slack.sendMessage/state
```

**DRY_RUN** — state transitions, calls never blocked:

```bash
curl -X POST http://localhost:8080/api/email/messages \
  -H "Content-Type: application/json" \
  -d '{"message":"hello"}'
```

**Programmatic** — no `@CircuitProtected` annotation:

```bash
curl -X POST http://localhost:8080/api/tickets \
  -H "Content-Type: application/json" \
  -d '{"subject":"billing issue"}'

curl http://localhost:8080/api/tickets/state
```

Disable failures:

```bash
curl -X POST "http://localhost:8080/api/demo/simulate-failures?enabled=false"
```

## Key files

| File | Shows |
|------|-------|
| `SlackNotificationService.java` | `@CircuitProtected` LIVE + `fallbackMethod` |
| `DryRunEmailService.java` | `mode = DRY_RUN` |
| `TicketService.java` | `CircuitBreakerRegistry.get().execute()` |
