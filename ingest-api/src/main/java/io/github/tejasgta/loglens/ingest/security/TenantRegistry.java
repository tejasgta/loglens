package io.github.tejasgta.loglens.ingest.security;

import java.util.Optional;

/** Resolves an API key to a tenant id. Mongo-backed implementation replaces the config one later. */
public interface TenantRegistry {

    Optional<String> resolveTenant(String apiKey);
}
