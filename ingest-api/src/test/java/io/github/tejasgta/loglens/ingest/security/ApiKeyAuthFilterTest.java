package io.github.tejasgta.loglens.ingest.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ApiKeyAuthFilterTest {

    private final TenantRegistry registry =
            key -> Optional.ofNullable(Map.of("good-key", "acme").get(key));
    private final ApiKeyAuthFilter filter = new ApiKeyAuthFilter(registry);

    @Test
    void rejectsMissingKey() throws Exception {
        var request = new MockHttpServletRequest("POST", "/v1/logs");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(401, response.getStatus());
    }

    @Test
    void rejectsUnknownKey() throws Exception {
        var request = new MockHttpServletRequest("POST", "/v1/logs");
        request.addHeader("X-API-Key", "bad-key");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(401, response.getStatus());
    }

    @Test
    void setsTenantAttributeOnValidKey() throws Exception {
        var request = new MockHttpServletRequest("POST", "/v1/logs");
        request.addHeader("X-API-Key", "good-key");
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        assertEquals("acme", request.getAttribute(ApiKeyAuthFilter.TENANT_ATTRIBUTE));
        assertEquals(200, response.getStatus());
    }

    @Test
    void skipsNonApiPaths() {
        var request = new MockHttpServletRequest("GET", "/actuator/health");
        assertTrue(filter.shouldNotFilter(request));
    }
}
