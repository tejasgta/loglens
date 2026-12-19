package io.github.tejasgta.loglens.ingest.service;

import io.github.tejasgta.loglens.common.kafka.Topics;
import io.github.tejasgta.loglens.common.model.LogEvent;
import io.github.tejasgta.loglens.ingest.api.dto.IngestBatchRequest;
import io.github.tejasgta.loglens.ingest.api.dto.LogEventRequest;
import io.github.tejasgta.loglens.ingest.ratelimit.RateLimiter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SuppressWarnings("unchecked")
class LogIngestServiceTest {

    private final KafkaTemplate<String, LogEvent> kafkaTemplate = mock(KafkaTemplate.class);
    private final RateLimiter rateLimiter = mock(RateLimiter.class);
    private final LogIngestService service = new LogIngestService(kafkaTemplate, rateLimiter);

    @Test
    void publishesTenantTaggedEventsToRawTopic() {
        when(rateLimiter.tryAcquire("acme", 2)).thenReturn(true);
        when(kafkaTemplate.send(anyString(), anyString(), any(LogEvent.class)))
                .thenReturn(sendFuture());

        var batch = new IngestBatchRequest(List.of(
                event("payment failed"), event("retrying payment")));
        int accepted = service.ingest("acme", batch);

        assertEquals(2, accepted);
        var captor = ArgumentCaptor.forClass(LogEvent.class);
        verify(kafkaTemplate, times(2))
                .send(eq(Topics.LOGS_RAW), eq("acme:checkout"), captor.capture());
        LogEvent sent = captor.getValue();
        assertEquals("acme", sent.tenantId());
        assertNotNull(sent.receivedAt());
    }

    @Test
    void rejectsWhenRateLimited() {
        when(rateLimiter.tryAcquire("acme", 1)).thenReturn(false);
        var batch = new IngestBatchRequest(List.of(event("boom")));
        assertThrows(LogIngestService.RateLimitExceededException.class,
                () -> service.ingest("acme", batch));
        verify(kafkaTemplate, never()).send(anyString(), anyString(), any());
    }

    @Test
    void countsOnlySuccessfulPublishes() {
        when(rateLimiter.tryAcquire("acme", 2)).thenReturn(true);
        when(kafkaTemplate.send(anyString(), anyString(), any(LogEvent.class)))
                .thenReturn(sendFuture())
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker down")));

        int accepted = service.ingest("acme",
                new IngestBatchRequest(List.of(event("a"), event("b"))));
        assertEquals(1, accepted);
    }

    private LogEventRequest event(String message) {
        return new LogEventRequest("checkout", null, "ERROR", message,
                "host-1", "prod", null, null);
    }

    private CompletableFuture<SendResult<String, LogEvent>> sendFuture() {
        return CompletableFuture.completedFuture(null);
    }
}
