package com.framework.utils;

import com.framework.config.ConfigManager;
import com.framework.constants.FrameworkConstants;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fetches and caches OAuth2 client-credentials tokens per environment.
 * Supports manual token override via the {@code -Dauth.token} system property.
 */
public final class TokenManager {

    private static final Logger log = LoggerFactory.getLogger(TokenManager.class);

    /** Cached tokens keyed by environment name. */
    private static final Map<String, CachedToken> TOKEN_CACHE = new ConcurrentHashMap<>();

    private TokenManager() {}

    /**
     * Returns a valid bearer token for the current environment.
     * Uses the manual override system property if present; otherwise fetches from the token endpoint.
     */
    public static String getToken() {
        String manualToken = System.getProperty(FrameworkConstants.SYSPROP_AUTH_TOKEN);
        if (manualToken != null && !manualToken.isBlank()) {
            log.debug("Using manually provided auth token from system property");
            return manualToken;
        }

        String env = ConfigManager.INSTANCE.getActiveEnv();
        CachedToken cached = TOKEN_CACHE.get(env);
        if (cached != null && !cached.isExpired()) {
            log.debug("Using cached token for env '{}'", env);
            return cached.token;
        }

        String freshToken = fetchToken();
        TOKEN_CACHE.put(env, new CachedToken(freshToken, System.currentTimeMillis() + 3_600_000L));
        return freshToken;
    }

    /** Clears the token cache (e.g. after expiry or test suite reset). */
    public static void evictCache() {
        TOKEN_CACHE.clear();
    }

    /**
     * Performs a client-credentials token fetch against the configured auth endpoint.
     * Configure {@code auth.client.id} and {@code auth.client.secret} in the env properties file.
     */
    private static String fetchToken() {
        ConfigManager cfg = ConfigManager.INSTANCE;
        String tokenEndpoint = cfg.getPropertyOrDefault(FrameworkConstants.PROP_AUTH_TOKEN_ENDPOINT, "/auth/token");
        String clientId = cfg.getPropertyOrDefault(FrameworkConstants.PROP_AUTH_CLIENT_ID, "");
        String clientSecret = cfg.getPropertyOrDefault(FrameworkConstants.PROP_AUTH_CLIENT_SECRET, "");

        log.info("Fetching new auth token from: {}{}", cfg.getBaseUri(), tokenEndpoint);

        Response response = RestAssured
                .given()
                .baseUri(cfg.getBaseUri())
                .contentType("application/x-www-form-urlencoded")
                .formParam("grant_type", "client_credentials")
                .formParam("client_id", clientId)
                .formParam("client_secret", clientSecret)
                .post(tokenEndpoint);

        if (response.getStatusCode() != 200) {
            throw new RuntimeException("Token fetch failed with status " + response.getStatusCode()
                    + ": " + response.getBody().asString());
        }

        String token = response.jsonPath().getString("access_token");
        if (token == null || token.isBlank()) {
            throw new RuntimeException("access_token not found in token response");
        }
        return token;
    }

    private record CachedToken(String token, long expiresAtMs) {
        boolean isExpired() {
            return System.currentTimeMillis() >= expiresAtMs - 60_000L;
        }
    }
}
