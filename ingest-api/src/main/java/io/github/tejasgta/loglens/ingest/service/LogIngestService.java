package io.github.tejasgta.loglens.ingest.service;

import io.github.tejasgta.loglens.common.kafka.Topics;
import io.github.tejasgta.loglens.common.model.LogEvent;
import io.github.tejasgta.loglens.common.model.LogLevel;
import io.github.tejasgta.loglens.ingest.api.dto.IngestBatchRequest;
import io.github.tejasgta.loglens.ingest.api.dto.LogEventRequest;
import io.github.tejasgta.loglens.ingest.ratelimit.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Validates, tenant-tags and publishes a batch to {@code logs.raw}.
 * Partition key {@code tenant:service} keeps per-service ordering per tenant.
 */
@Service
public class LogIngestService {

    private static final Logger log = LoggerFactory.getLogger(LogIngestService.class);

    private final KafkaTemplate<String, LogEvent> kafkaTemplate;
    private final RateLimiter rateLimiter;

    public LogIngestService(KafkaTemplate<String, LogEvent> kafkaTemplate, RateLimiter rateLimiter) {
        this.kafkaTemplate = kafkaTemplate;
        this.rateLimiter = rateLimiter;
    }

    /**
     * @return number of events accepted onto Kafka
     * @throws RateLimitExceededException if the tenant is over their window limit
     */
    public int ingest(String tenantId, IngestBatchRequest batch) {
        if (!rateLimiter.tryAcquire(tenantId, batch.events().size())) {
            throw new RateLimitExceededException(tenantId);
        }

        Instant receivedAt = Instant.now();
        List<CompletableFuture<SendResult<String, LogEvent>>> sends = batch.events().stream()
                .map(req -> toEvent(tenantId, req, receivedAt))
                .map(event -> kafkaTemplate.send(Topics.LOGS_RAW, event.partitionKey(), event)
                        .whenComplete((result, ex) -> {
                            if (ex != null) {
                                log.error("Failed to publish event for service={} tenant={}: {}",
                                        event.service(), tenantId, ex.getMessage());
                            }
                        }))
                .toList();

        return sends.stream()
                .mapToInt(f -> f.handle((r, ex) -> ex == null ? 1 : 0).join())
                .sum();
    }

    private LogEvent toEvent(String tenantId, LogEventRequest req, Instant receivedAt) {
        return new LogEvent(
                tenantId,
                req.service(),
                req.timestamp() != null ? req.timestamp() : receivedAt,
                receivedAt,
                LogLevel.from(req.level()),
                req.message(),
                req.host(),
                req.env(),
                req.traceId(),
                req.attributes());
    }

    public static class RateLimitExceededException extends RuntimeException {
        public RateLimitExceededException(String tenantId) {
            super("Rate limit exceeded for tenant " + tenantId);
        }
    }
}
