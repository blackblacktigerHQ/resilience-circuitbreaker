# redis-shared-state-example

Two JVM instances share **one circuit per resource key** via Redis — when instance A opens the circuit, instance B sees `OPEN` immediately.

## Run

Server ports: **8086** (pod-a default), **8087** (pod-b).

Terminal 1 — Redis:

```bash
cd examples/redis-shared-state-example
docker compose up -d
```

Terminal 2 — instance A (port 8086):

```bash
mvn spring-boot:run -Ddemo.instance-id=pod-a
```

Terminal 3 — instance B (port 8087):

```bash
mvn spring-boot:run -Ddemo.instance-id=pod-b -Dspring-boot.run.arguments=--server.port=8087
```

## Copy-paste: shared OPEN state

Enable failures on **pod-a** and open the circuit:

```bash
curl -X POST "http://localhost:8086/api/demo/simulate-failures?enabled=true"

for i in 1 2 3; do
  curl -s -X POST http://localhost:8086/api/slack/messages \
    -H "Content-Type: application/json" \
    -d '{"message":"hello"}'
  echo
done

curl http://localhost:8086/api/slack/state
```

**pod-b** sees the same OPEN state (no failures sent from pod-b):

```bash
curl http://localhost:8087/api/slack/state
```

pod-b calls return fallback without re-discovering the failure:

```bash
curl -X POST http://localhost:8087/api/slack/messages \
  -H "Content-Type: application/json" \
  -d '{"message":"from-pod-b"}'
```

Redis key: `cb:GLOBAL:EXTERNAL_API:slack.sendMessage:state`

```bash
redis-cli HGETALL cb:GLOBAL:EXTERNAL_API:slack.sendMessage:state
```

## Key config

`application.yml` — `store-type: redis`. See [docs/REDIS.md](../../docs/REDIS.md) for production setup.
