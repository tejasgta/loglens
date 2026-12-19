package io.github.tejasgta.loglens.processor.pipeline;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PiiMaskerTest {

    private final PiiMasker masker = new PiiMasker();

    @Test
    void masksEmail() {
        assertEquals("login failed for [EMAIL]",
                masker.mask("login failed for alice@example.com"));
    }

    @Test
    void masksCreditCard() {
        assertEquals("charged card [CARD]",
                masker.mask("charged card 4111 1111 1111 1111"));
    }

    @Test
    void masksSsn() {
        assertEquals("ssn=[SSN] on file", masker.mask("ssn=123-45-6789 on file"));
    }

    @Test
    void masksIpAddress() {
        assertEquals("request from [IP] rejected",
                masker.mask("request from 192.168.1.42 rejected"));
    }

    @Test
    void masksBearerToken() {
        assertEquals("auth header Bearer [TOKEN] expired",
                masker.mask("auth header Bearer eyJhbGciOiJIUzI1NiJ9 expired"));
    }

    @Test
    void masksInlineSecrets() {
        assertEquals("config password=[REDACTED] loaded",
                masker.mask("config password=hunter2 loaded"));
        assertEquals("api_key=[REDACTED] rotated",
                masker.mask("api_key=AKIA123456 rotated"));
    }

    @Test
    void leavesCleanMessagesUntouched() {
        String clean = "order 42 shipped in 3ms";
        assertEquals(clean, masker.mask(clean));
    }

    @Test
    void handlesNullAndBlank() {
        assertNull(masker.mask(null));
        assertEquals("", masker.mask(""));
    }
}
