package io.github.tejasgta.loglens.processor.pipeline;

import io.github.tejasgta.loglens.common.model.LogEvent;
import io.github.tejasgta.loglens.common.model.LogLevel;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProcessingPipelineTest {

    private final ProcessingPipeline pipeline =
            new ProcessingPipeline(new GrokParser(), new PiiMasker(), new LogEnricher());

    private LogEvent event(String message, Map<String, String> attributes) {
        return new LogEvent("acme", "checkout", Instant.now(), Instant.now(),
                LogLevel.ERROR, message, "host-1", "prod", "trace-1", attributes);
    }

    @Test
    void masksPiiAndFlagsIt() {
        LogEvent out = pipeline.process(event("user bob@corp.io failed login", null));
        assertEquals("user [EMAIL] failed login", out.message());
        assertEquals("true", out.attributes().get("pii.masked"));
    }

    @Test
    void extractsGrokFieldsIntoAttributes() {
        LogEvent out = pipeline.process(event(
                "2024-01-15 10:23:45,123 [t1] WARN c.e.Svc - slow query",
                Map.of("format", "log4j")));
        assertEquals("WARN", out.attributes().get("level"));
        assertEquals("c.e.Svc", out.attributes().get("logger"));
    }

    @Test
    void enrichesWithPipelineMetadata() {
        LogEvent out = pipeline.process(event("ok", null));
        assertEquals("log-processor", out.attributes().get("pipeline"));
        assertEquals("prod", out.attributes().get("env"));
        assertEquals("false", out.attributes().get("pii.masked"));
        assertEquals("acme", out.tenantId());
    }
}
