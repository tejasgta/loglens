# ADR-0001: Kafka topic topology and delivery semantics

## Status
Accepted

## Context
LogLens needs a durable ingest path where raw events can be re-processed
independently of indexing, and where a poison message can never block a partition.

## Decision
Three topics per stage boundary:

```
logs.raw ──(log-processor)──► logs.parsed ──(indexer)──► Elasticsearch
                              └─ failures ─► logs.dlq
```

- `logs.raw` — validated, tenant-tagged, unmodified payloads (enables replay +
  re-parse after parser fixes)
- `logs.parsed` — grok-extracted, PII-masked, enriched events ready for indexing
- `logs.dlq` — processing failures wrapped with topic/partition/offset + error

Records are keyed `tenantId:service` so per-service ordering holds within a tenant
without one hot tenant starving others.

Producers run `enable.idempotence=true, acks=all`; consumers ack in batches after
the downstream produce succeeds. Net effect: **at-least-once end-to-end**, with
idempotency handled at the sink (ES indexing will use deterministic document IDs
from a content hash — see future ADR on exactly-once indexing).

## Alternatives considered
- Single topic with stage field — couples consumers, no clean replay boundary.
- Kafka Streams for the pipeline — heavier; plain consumer/producer keeps
  per-stage scaling independent and easier to reason about.

## Consequences
- Re-processing = replay `logs.raw` with a new consumer group.
- PII masking is not retroactive on `logs.raw` (by design, for replay); retention
  on `logs.raw` should be shorter than on `logs.parsed`.
