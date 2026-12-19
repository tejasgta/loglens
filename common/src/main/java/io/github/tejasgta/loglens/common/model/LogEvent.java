package io.github.tejasgta.loglens.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/**
 * Canonical log event flowing through the pipeline.
 *
 * <p>{@code tenantId}, {@code receivedAt} and enrichment fields are populated by the
 * platform (ingest API / processors), never trusted from the client payload.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LogEvent(
        String tenantId,
        String service,
        Instant timestamp,
        Instant receivedAt,
        LogLevel level,
        String message,
        String host,
        String env,
        String traceId,
        Map<String, String> attributes) {

    public LogEvent withTenant(String tenantId, Instant receivedAt) {
        return new LogEvent(tenantId, service, timestamp, receivedAt, level, message,
                host, env, traceId, attributes);
    }

    public LogEvent withAttributes(Map<String, String> attributes) {
        return new LogEvent(tenantId, service, timestamp, receivedAt, level, message,
                host, env, traceId, attributes);
    }

    /** Kafka record key: keeps per-tenant ordering per service on one partition. */
    public String partitionKey() {
        return tenantId + ":" + service;
    }
}
