package io.github.tejasgta.loglens.ingest.api;

import io.github.tejasgta.loglens.ingest.api.dto.IngestBatchRequest;
import io.github.tejasgta.loglens.ingest.api.dto.IngestResponse;
import io.github.tejasgta.loglens.ingest.security.ApiKeyAuthFilter;
import io.github.tejasgta.loglens.ingest.service.LogIngestService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/logs")
public class IngestController {

    private final LogIngestService ingestService;

    public IngestController(LogIngestService ingestService) {
        this.ingestService = ingestService;
    }

    @PostMapping
    public ResponseEntity<IngestResponse> ingest(
            @Valid @RequestBody IngestBatchRequest batch,
            HttpServletRequest request) {
        String tenantId = (String) request.getAttribute(ApiKeyAuthFilter.TENANT_ATTRIBUTE);
        int accepted = ingestService.ingest(tenantId, batch);
        return ResponseEntity.accepted().body(new IngestResponse(accepted, tenantId));
    }

    @ExceptionHandler(LogIngestService.RateLimitExceededException.class)
    public ResponseEntity<String> rateLimited(LogIngestService.RateLimitExceededException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(e.getMessage());
    }
}
