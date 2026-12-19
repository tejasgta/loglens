package io.github.tejasgta.loglens.ingest.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Map;

/** Client-supplied log event. Tenant identity comes from the API key, not the payload. */
public record LogEventRequest(
        @NotBlank @Size(max = 128) String service,
        Instant timestamp,
        @Size(max = 16) String level,
        @NotBlank @Size(max = 16_384) String message,
        @Size(max = 128) String host,
        @Size(max = 64) String env,
        @Size(max = 128) String traceId,
        Map<String, String> attributes) {
}
