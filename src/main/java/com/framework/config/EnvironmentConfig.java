package com.framework.config;

/**
 * Typed value object representing the resolved configuration for the active environment.
 * Populated from {@link ConfigManager} on demand.
 */
public class EnvironmentConfig {

    private final String baseUri;
    private final String basePath;
    private final long timeoutMs;
    private final String authTokenEndpoint;
    private final String authClientId;
    private final String authClientSecret;
    private final boolean logRequestResponse;

    private EnvironmentConfig(Builder builder) {
        this.baseUri = builder.baseUri;
        this.basePath = builder.basePath;
        this.timeoutMs = builder.timeoutMs;
        this.authTokenEndpoint = builder.authTokenEndpoint;
        this.authClientId = builder.authClientId;
        this.authClientSecret = builder.authClientSecret;
        this.logRequestResponse = builder.logRequestResponse;
    }

    /** Creates an {@link EnvironmentConfig} populated from the active {@link ConfigManager}. */
    public static EnvironmentConfig fromConfigManager() {
        ConfigManager cfg = ConfigManager.INSTANCE;
        return new Builder()
                .baseUri(cfg.getBaseUri())
                .basePath(cfg.getBasePath())
                .timeoutMs(cfg.getTimeoutMs())
                .authTokenEndpoint(cfg.getPropertyOrDefault("auth.token.endpoint", "/auth/token"))
                .authClientId(cfg.getPropertyOrDefault("auth.client.id", ""))
                .authClientSecret(cfg.getPropertyOrDefault("auth.client.secret", ""))
                .logRequestResponse(cfg.isRequestResponseLoggingEnabled())
                .build();
    }

    public String getBaseUri() { return baseUri; }
    public String getBasePath() { return basePath; }
    public long getTimeoutMs() { return timeoutMs; }
    public String getAuthTokenEndpoint() { return authTokenEndpoint; }
    public String getAuthClientId() { return authClientId; }
    public String getAuthClientSecret() { return authClientSecret; }
    public boolean isLogRequestResponse() { return logRequestResponse; }

    public static class Builder {
        private String baseUri;
        private String basePath;
        private long timeoutMs;
        private String authTokenEndpoint;
        private String authClientId;
        private String authClientSecret;
        private boolean logRequestResponse;

        public Builder baseUri(String v) { this.baseUri = v; return this; }
        public Builder basePath(String v) { this.basePath = v; return this; }
        public Builder timeoutMs(long v) { this.timeoutMs = v; return this; }
        public Builder authTokenEndpoint(String v) { this.authTokenEndpoint = v; return this; }
        public Builder authClientId(String v) { this.authClientId = v; return this; }
        public Builder authClientSecret(String v) { this.authClientSecret = v; return this; }
        public Builder logRequestResponse(boolean v) { this.logRequestResponse = v; return this; }
        public EnvironmentConfig build() { return new EnvironmentConfig(this); }
    }
}
