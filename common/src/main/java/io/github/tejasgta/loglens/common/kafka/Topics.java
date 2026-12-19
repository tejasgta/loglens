package io.github.tejasgta.loglens.common.kafka;

/** Kafka topic topology for the log pipeline. */
public final class Topics {

    /** Raw events as accepted by the ingest API (validated, tenant-tagged). */
    public static final String LOGS_RAW = "logs.raw";

    /** Parsed, enriched, PII-masked events ready for indexing. */
    public static final String LOGS_PARSED = "logs.parsed";

    /** Events that failed processing after retries, with error metadata. */
    public static final String LOGS_DLQ = "logs.dlq";

    /** Fired alert notifications (consumed by loglens-ai + webhook dispatcher). */
    public static final String ALERTS = "alerts";

    private Topics() {
    }
}
