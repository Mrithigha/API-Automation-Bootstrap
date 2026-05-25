package com.framework.stepdefs;

import com.framework.context.ScenarioContext;
import com.framework.utils.HeaderManager;
import com.framework.utils.TestDataReader;
import com.framework.utils.TokenManager;
import io.cucumber.java.en.Given;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Step definitions for authentication setup within scenarios.
 */
public class AuthSteps {

    private static final Logger log = LoggerFactory.getLogger(AuthSteps.class);

    private final ScenarioContext ctx;

    public AuthSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    /**
     * Resolves credentials from testdata.json for the named user type and applies a token.
     * Test data path: {@code <service>.credentials.<userType>}.
     */
    @Given("I am authenticated as {string}")
    public void iAmAuthenticatedAs(String userType) {
        log.info("Authenticating as: {}", userType);
        String service = (String) ctx.get("currentService");
        String basePath = (service != null ? service + "." : "") + "credentials." + userType;

        String username = TestDataReader.getString(basePath + ".username");
        String password = TestDataReader.getString(basePath + ".password");
        log.debug("Credentials resolved for user type '{}': username={}", userType, username);

        // For jsonplaceholder sample scenarios no real token is needed; use a stub token.
        String token = resolveTokenForUser(username, password);
        HeaderManager.setAuthToken(ctx, token);
    }

    /** Removes the Authorization header so the request is sent unauthenticated. */
    @Given("I am unauthenticated")
    public void iAmUnauthenticated() {
        HeaderManager.clearAuth(ctx);
        log.debug("Auth header cleared — request will be unauthenticated");
    }

    /**
     * Resolves a token for the given credentials.
     * Falls back to a stub token when no real auth server is configured.
     */
    private String resolveTokenForUser(String username, String password) {
        String manualToken = System.getProperty("auth.token");
        if (manualToken != null && !manualToken.isBlank()) {
            return manualToken;
        }
        // Stub token for local/sample runs without a real auth server
        return "stub-token-for-" + username;
    }
}
