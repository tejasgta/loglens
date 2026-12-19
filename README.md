# LogLens

**Real-time log analytics & observability platform — a mini Datadog / ELK.**

Ingest logs from any service → parse/enrich → search in Elasticsearch → alert on
anomalies → summarize incidents with AI. Multi-tenant, DLQ-guarded pipeline, live-tail UI.

## Stack

`Java 21` `Spring Boot 3` `Kafka` `Elasticsearch` `MongoDB` `Redis` `S3` `Angular` · `Python/FastAPI` AI service

## Architecture

```
apps → Ingest API ──► Kafka (logs.raw) ──► Processors ──► logs.parsed ──► Elasticsearch (hot)
            │              │   parse/enrich/PII-mask        │
            │              ▼                                ▼
        Redis rate     logs.dlq                        S3 (cold, replay)
        limiting                                         MongoDB (tenants,
            │                                            dashboards, alerts)
            ▼
      Alert engine ──► loglens-ai (FastAPI) ──► Slack/email
      (z-score anomaly)   AI incident summaries · NL→ES queries · MCP server
```

## Modules

| Module | Status | Responsibility |
|---|---|---|
| `common` | ✅ | `LogEvent` model, topic topology, shared JSON serde |
| `ingest-api` | ✅ | `POST /v1/logs` batch ingest, `X-API-Key` → tenant resolution, Redis sliding-window rate limiting, idempotent Kafka producer |
| `log-processor` | ✅ | `logs.raw` → grok parse → PII mask → enrich → `logs.parsed`; failures → `logs.dlq` |
| `alert-engine` | 🔲 | Threshold + z-score anomaly detection → `alerts` topic / webhooks |
| Elasticsearch indexer | 🔲 | Bulk indexing, ILM (hot→warm→delete), `date_histogram` aggs |
| `loglens-ai` | 🔲 | Python/FastAPI — AI incident summaries, NL→ES query, MCP server |
| `ui` (Angular) | 🔲 | Live tail (SSE), query bar, volume histogram, dashboards |

## Run it

```bash
docker compose up -d          # Kafka (KRaft), ES, Mongo, Redis, kafka-ui :8989

./gradlew :ingest-api:bootRun     # :8080  — add -Dspring.profiles.active=dev for in-memory rate limiter
./gradlew :log-processor:bootRun  # :8081

curl -X POST localhost:8080/v1/logs \
  -H 'X-API-Key: dev-key' -H 'Content-Type: application/json' \
  -d '{"events":[{"service":"checkout","level":"ERROR","message":"payment failed for user bob@corp.io"}]}'
```

## Design decisions

- [ADR-0001: Kafka topic topology and delivery semantics](docs/adr/0001-kafka-topology.md)
- Producers: `enable.idempotence=true, acks=all`; key `tenant:service` preserves per-service ordering
- PII masked once in `log-processor`; `logs.raw` retains originals for replay (short retention)
- Tenant registry is config-backed in dev; MongoDB-backed impl lands with the alert-engine work

## Quality bar

- [x] Unit tests across ingest + processing pipeline (25 tests)
- [x] `docker compose up` runs all infra
- [x] GitHub Actions CI — build + test
- [ ] Testcontainers integration tests (Kafka, ES, Mongo, Redis)
- [ ] Micrometer + Prometheus + Grafana + OpenTelemetry
- [ ] k6 load tests with published throughput numbers
- [ ] Demo GIF / live deploy
