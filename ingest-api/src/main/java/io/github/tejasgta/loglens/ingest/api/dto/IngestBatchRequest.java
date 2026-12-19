package io.github.tejasgta.loglens.ingest.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record IngestBatchRequest(
        @NotEmpty @Size(max = 1_000) List<@Valid LogEventRequest> events) {
}
