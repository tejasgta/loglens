package io.github.tejasgta.loglens.processor.pipeline;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class GrokParserTest {

    private final GrokParser parser = new GrokParser();

    @Test
    void parsesApacheCommonLog() {
        Optional<Map<String, String>> fields = parser.extract("apache_common",
                "127.0.0.1 - frank [10/Oct/2000:13:55:36 -0700] \"GET /apache_pb.gif HTTP/1.0\" 200 2326");
        assertTrue(fields.isPresent());
        assertEquals("10/Oct/2000:13:55:36 -0700", fields.get().get("ts"));
        assertEquals("127.0.0.1", fields.get().get("clientip"));
        assertEquals("GET", fields.get().get("method"));
        assertEquals("/apache_pb.gif", fields.get().get("path"));
        assertEquals("200", fields.get().get("status"));
    }

    @Test
    void parsesLog4jLine() {
        Optional<Map<String, String>> fields = parser.extract("log4j",
                "2024-01-15 10:23:45,123 [http-nio-8080-exec-1] ERROR c.e.OrderService - payment declined");
        assertTrue(fields.isPresent());
        assertEquals("ERROR", fields.get().get("level"));
        assertEquals("c.e.OrderService", fields.get().get("logger"));
        assertEquals("payment declined", fields.get().get("msg"));
    }

    @Test
    void returnsEmptyForUnknownFormat() {
        assertTrue(parser.extract("json", "{}").isEmpty());
        assertFalse(parser.supports("json"));
    }

    @Test
    void returnsEmptyWhenMessageDoesNotMatch() {
        assertTrue(parser.extract("apache_common", "not a log line").isEmpty());
    }
}
