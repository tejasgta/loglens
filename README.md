# LogLens

**Real-time log analytics & observability platform — a mini Datadog / ELK.**

> 🚧 **Active development** — core pipeline landing incrementally.

Ingest logs from any service → parse/enrich → search in Elasticsearch → alert on anomalies → summarize incidents with AI. Multi-tenant, exactly-once indexing, and a live-tail UI.

## Stack

`Java 21` `Spring Boot 3` `Kafka` `Elasticsearch` `MongoDB` `Redis` `S3` `Angular` · `Python/FastAPI` AI service

## Architecture

```
apps → Ingest API ──► Kafka (logs.raw) ──► Processors ──► Elasticsearch (hot)
            │              │   parse/enrich/PII-mask         │
            │              ▼                                 ▼
        Redis rate     logs.dlq / retry                 S3 (cold, replay)
        limiting                                         MongoDB (tenants,
            │                                            dashboards, alerts)
            ▼
      Alert engine ──► loglens-ai (FastAPI) ──► Slack/email
      (z-score anomaly)   AI incident summaries · NL→ES queries · MCP server
```

## Components

| Component | Responsibility |
|---|---|
| Ingest API + Java SDK | HTTP log ingestion, per-tenant API keys, Redis rate limiting |
| Kafka topology | `logs.raw` (partitioned by service) → `logs.parsed` → `logs.dlq` + retry topics |
| Processors | JSON/grok parsing, PII masking, enrichment (env, host, trace id) |
| Elasticsearch | Hot index with ILM, index templates, bulk indexing, `date_histogram` aggs |
| S3 cold tier | Compressed hourly batches + replay back into Kafka |
| MongoDB | Tenants, saved queries, dashboards, alert rules |
| Redis | Sliding-window error counters, alert dedup, query cache |
| Alert engine | Threshold + anomaly detection → webhooks |
| `loglens-ai` | Python/FastAPI — AI incident summaries, NL→ES query, log clustering, MCP server |
| Angular UI | Live tail (SSE), query bar, volume histogram, dashboards |

## Quality bar

- [ ] `docker compose up` runs the entire system
- [ ] Testcontainers integration tests (Kafka, Postgres, Mongo, Redis, ES)
- [ ] GitHub Actions CI → build, test, coverage, Docker image
- [ ] Micrometer + Prometheus + Grafana + OpenTelemetry
- [ ] k6 load tests with published throughput numbers
- [ ] ADRs in `docs/adr` · demo GIF

## Design docs

ADRs and architecture diagrams land in `docs/` as components ship.
