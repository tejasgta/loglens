package io.github.tejasgta.loglens.processor.pipeline;

import io.github.tejasgta.loglens.common.model.LogEvent;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * raw event → (optional grok extraction) → PII masking → enrichment → parsed event.
 * Pure transformation — Kafka plumbing lives in the listener, so this is unit-testable.
 */
@Component
public class ProcessingPipeline {

    private final GrokParser grokParser;
    private final PiiMasker piiMasker;
    private final LogEnricher enricher;

    public ProcessingPipeline(GrokParser grokParser, PiiMasker piiMasker, LogEnricher enricher) {
        this.grokParser = grokParser;
        this.piiMasker = piiMasker;
        this.enricher = enricher;
    }

    public LogEvent process(LogEvent raw) {
        Map<String, String> attributes = raw.attributes() == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(raw.attributes());

        String format = attributes.get("format");
        if (format != null && grokParser.supports(format)) {
            grokParser.extract(format, raw.message()).ifPresent(attributes::putAll);
        }

        String masked = piiMasker.mask(raw.message());
        attributes.put("pii.masked", String.valueOf(!masked.equals(raw.message())));

        LogEvent parsed = new LogEvent(raw.tenantId(), raw.service(), raw.timestamp(),
                raw.receivedAt(), raw.level(), masked, raw.host(), raw.env(),
                raw.traceId(), attributes);
        return enricher.enrich(parsed);
    }
}
