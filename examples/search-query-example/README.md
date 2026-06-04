# search-query-example

Protect Elasticsearch/OpenSearch-style **report search** per tenant and **query category**. One tenant’s expensive aggregations can open `search.reports.expensive` while basic lookups on the same tenant keep using `search.reports.basic`.

Resource keys:

- `{tenantId}:EXTERNAL_API:search.reports.basic`
- `{tenantId}:EXTERNAL_API:search.reports.expensive`

## 1. Expensive search protection

Heavy report queries (wide date ranges, deep aggregations, scripted fields) share one cluster but should not share one circuit. Map `queryType=expensive` to `search.reports.expensive` and `queryType=basic` to `search.reports.basic` so slow-call and failure budgets apply per category.

`SearchQueryService` uses SpEL `resourceId = "#{@searchResourceKeys.resourceId(#queryType)}"` with `fallbackMethod = "searchDegraded"` for cached or simplified results when OPEN.

## 2. Shared search infrastructure

The simulator models a **global** cluster (`healthy` / `slow` / `failing`). All tenants hit the same simulated OpenSearch, but circuits remain **per tenant + resource id**. Production: one cluster, many tenants — isolate blast radius with resource keys, not separate clusters per tenant.

## 3. One bad query class isolation

When `mode=failing`, only the **expensive** path invokes the simulator failure; **basic** queries stay fast. Opening `acme:EXTERNAL_API:search.reports.expensive` does not open `acme:EXTERNAL_API:search.reports.basic`. A runaway expensive dashboard cannot trip the circuit for simple typeahead-style basic searches.

## 4. Run

Server port: **8084**.

```bash
cd examples/search-query-example
mvn spring-boot:run
```

From the repo root:

```bash
mvn -pl examples/search-query-example spring-boot:run
```

## 5. Prerequisites

- Java 21
- Maven 3.9+
- `<parameters>true</parameters>` in `pom.xml` for SpEL `#tenantId` and `#queryType`

## 6. API endpoints

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/search/{tenantId}/reports?queryType=basic\|expensive` | LIVE search (category selects circuit) |
| `POST` | `/api/simulator/search/mode?mode=healthy\|slow\|failing` | Global cluster behavior |
| `GET` | `/api/circuit-breakers/{tenantId}/{resourceType}/{resourceId}` | Circuit state |

## 7. Copy-paste: expensive failures, basic still works

```bash
curl -X POST "http://localhost:8084/api/simulator/search/mode?mode=failing"

for i in 1 2 3; do
  curl -s "http://localhost:8084/api/search/acme/reports?queryType=expensive"
  echo
done

curl -s "http://localhost:8084/api/search/acme/reports?queryType=expensive"
# → search-degraded:acme:expensive

curl -s "http://localhost:8084/api/search/acme/reports?queryType=basic"
# → search-ok:acme:basic:...

curl "http://localhost:8084/api/circuit-breakers/acme/EXTERNAL_API/search.reports.expensive"
curl "http://localhost:8084/api/circuit-breakers/acme/EXTERNAL_API/search.reports.basic"
```

Expected: expensive → `"state":"OPEN"`, basic → `"state":"CLOSED"`.

## 8. Copy-paste: tenant isolation on expensive circuit

```bash
curl "http://localhost:8084/api/circuit-breakers/globex/EXTERNAL_API/search.reports.expensive"
# → CLOSED while acme expensive is OPEN

curl -X POST "http://localhost:8084/api/simulator/search/mode?mode=healthy"
curl -s "http://localhost:8084/api/search/globex/reports?queryType=expensive"
```

## 9. Slow-call rate (expensive only)

```bash
curl -X POST "http://localhost:8084/api/simulator/search/mode?mode=slow"

for i in 1 2 3 4; do
  curl -s "http://localhost:8084/api/search/acme/reports?queryType=expensive"
  echo
done

curl "http://localhost:8084/api/circuit-breakers/acme/EXTERNAL_API/search.reports.expensive"

curl -s "http://localhost:8084/api/search/acme/reports?queryType=basic"
```

`mode=slow` sleeps 2.5s on expensive only; basic stays sub-second. `slow-call-threshold-in-secs: 1` in `application.yml` plus `DemoCircuitBreakerConfiguration` type override.

## 10. Key files and verify

| File | Role |
|------|------|
| `SearchQueryService.java` | `@CircuitProtected` with SpEL resource id from `queryType` |
| `SearchResourceKeys.java` | `search.reports.basic` / `search.reports.expensive` mapping |
| `SimulatedSearchClient.java` | Applies simulator only on expensive path |
| `SearchSimulatorService.java` | Global cluster modes |
| `CircuitBreakerStatusController.java` | Inspect per-tenant circuit state |

```bash
mvn -pl examples/search-query-example test
```
