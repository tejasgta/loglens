package io.github.tejasgta.loglens.ingest.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Dev/bootstrap tenant registry backed by configuration ({@code loglens.tenants}).
 * Production tenants live in MongoDB — this keeps local runs dependency-light.
 */
@Component
@ConfigurationProperties(prefix = "loglens.tenants")
public class ConfigTenantRegistry implements TenantRegistry {

    /** api-key -> tenant-id */
    private Map<String, String> keys = Map.of();

    @Override
    public Optional<String> resolveTenant(String apiKey) {
        return Optional.ofNullable(keys.get(apiKey));
    }

    public Map<String, String> getKeys() {
        return keys;
    }

    public void setKeys(Map<String, String> keys) {
        this.keys = keys;
    }
}
