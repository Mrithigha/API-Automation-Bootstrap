package com.framework.constants;

/**
 * Central repository for all framework-wide constant values.
 * All hardcoded strings that are not environment-specific belong here.
 */
public final class FrameworkConstants {

    private FrameworkConstants() {}

    // ===== Configuration file paths =====
    public static final String MASTER_CONFIG_FILE = "config/application.master";
    public static final String APP_PROPERTIES_PREFIX = "config/app.";
    public static final String APP_PROPERTIES_SUFFIX = ".properties";

    // ===== Test resource root paths =====
    public static final String PAYLOADS_BASE_PATH = "payloads/";
    public static final String SCHEMAS_BASE_PATH = "schemas/";
    public static final String TESTDATA_FILE = "testdata/testdata.json";

    // ===== ScenarioContext keys =====
    public static final String CTX_REQUEST = "request";
    public static final String CTX_RESPONSE = "response";
    public static final String CTX_PAYLOAD = "currentPayload";
    public static final String CTX_HEADERS = "currentHeaders";
    public static final String CTX_PATH_PARAMS = "currentPathParams";
    public static final String CTX_QUERY_PARAMS = "currentQueryParams";
    public static final String CTX_ENDPOINT = "currentEndpoint";
    public static final String CTX_METHOD = "currentMethod";
    public static final String CTX_SERVICE = "currentService";
    public static final String CTX_AUTH_TOKEN = "authToken";

    // ===== Error response envelope field names =====
    public static final String ERROR_CODE_FIELD = "error.code";
    public static final String ERROR_MESSAGE_FIELD = "error.message";

    // ===== Config property keys =====
    public static final String PROP_BASE_URI = "base.uri";
    public static final String PROP_BASE_PATH = "base.path";
    public static final String PROP_TIMEOUT_MS = "default.timeout.ms";
    public static final String PROP_AUTH_TOKEN_ENDPOINT = "auth.token.endpoint";
    public static final String PROP_AUTH_CLIENT_ID = "auth.client.id";
    public static final String PROP_AUTH_CLIENT_SECRET = "auth.client.secret";
    public static final String PROP_LOG_REQUEST_RESPONSE = "log.request.response";

    // ===== System property keys =====
    public static final String SYSPROP_ENV = "env";
    public static final String SYSPROP_LOG_REQUEST_RESPONSE = "log.request.response";
    public static final String SYSPROP_LOG_FULL_BODY = "log.full.body";
    public static final String SYSPROP_AUTH_TOKEN = "auth.token";
    public static final String SYSPROP_TAGS = "cucumber.filter.tags";

    // ===== Logging =====
    public static final String REQUEST_RESPONSE_LOGGER = "REQUEST_RESPONSE";
    public static final int MAX_LOG_BODY_BYTES = 10_000;

    // ===== HTTP =====
    public static final String CONTENT_TYPE_JSON = "application/json";
    public static final String ACCEPT_JSON = "application/json";
    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String CONTENT_TYPE_HEADER = "Content-Type";
    public static final String ACCEPT_HEADER = "Accept";

    // ===== Masked headers in logs =====
    public static final String[] MASKED_HEADERS = {"Authorization", "Cookie", "X-Api-Key"};

    // ===== Faker placeholder prefix/suffix =====
    public static final String PLACEHOLDER_PREFIX = "${";
    public static final String PLACEHOLDER_SUFFIX = "}";

    // ===== Defaults =====
    public static final String DEFAULT_ENV = "qa";
    public static final long DEFAULT_TIMEOUT_MS = 30_000L;
    public static final String INVALID_TOKEN_VALUE = "Bearer invalid.token.value";
    public static final String EXPIRED_TOKEN_VALUE = "Bearer expired.token.value";
}
