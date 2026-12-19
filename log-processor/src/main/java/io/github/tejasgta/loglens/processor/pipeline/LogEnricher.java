package io.github.tejasgta.loglens.processor.pipeline;

import io.github.tejasgta.loglens.common.model.LogEvent;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/** Adds platform metadata: processing timestamp, pipeline version, normalized env. */
@Component
public class LogEnricher {

    public LogEvent enrich(LogEvent event) {
        Map<String, String> attributes = event.attributes() == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(event.attributes());
        attributes.put("pipeline", "log-processor");
        attributes.putIfAbsent("env", event.env() != null ? event.env() : "unknown");
        return event.withAttributes(Map.copyOf(attributes));
    }
}
