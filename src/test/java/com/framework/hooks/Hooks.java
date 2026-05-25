package com.framework.hooks;

import com.framework.config.ConfigManager;
import com.framework.context.ScenarioContext;
import com.framework.utils.HeaderManager;
import com.framework.utils.TokenManager;
import io.cucumber.java.After;
import io.cucumber.java.AfterStep;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.restassured.RestAssured;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Cucumber lifecycle hooks.
 * Execution order: @Before → @BeforeStep → step → @AfterStep → @After.
 */
public class Hooks {

    private static final Logger log = LoggerFactory.getLogger(Hooks.class);

    private final ScenarioContext ctx;

    public Hooks(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    /** Runs before each scenario: resets state, logs banner, initialises headers, stores scenario reference. */
    @Before(order = 10)
    public void beforeScenario(Scenario scenario) {
        log.info("=".repeat(60));
        log.info("SCENARIO: {} | TAGS: {}", scenario.getName(), scenario.getSourceTagNames());
        log.info("ENV: {}", ConfigManager.INSTANCE.getActiveEnv());
        log.info("=".repeat(60));

        ctx.clear();
        ctx.setScenario(scenario);
        HeaderManager.initDefaults(ctx);
        RestAssured.reset();
    }

    /**
     * Fetches an auth token before scenarios tagged @auth.
     * Non-fatal: if no auth server is configured (e.g. jsonplaceholder sample runs),
     * logs a warning and continues so the scenario can assert its own auth expectations.
     */
    @Before(value = "@auth", order = 20)
    public void beforeAuthScenario(Scenario scenario) {
        log.debug("@auth hook: fetching token for scenario '{}'", scenario.getName());
        try {
            String token = TokenManager.getToken();
            HeaderManager.setAuthToken(ctx, token);
        } catch (Exception e) {
            log.warn("Token fetch skipped (no auth server configured): {}", e.getMessage());
        }
    }

    /** Attaches last request/response to the Cucumber report on step failure. */
    @AfterStep
    public void afterStep(Scenario scenario) {
        if (scenario.isFailed()) {
            String responseInfo = buildFailureDump();
            scenario.attach(responseInfo, "text/plain", "Failure Context Dump");
        }
    }

    /** Runs after each scenario: logs result, dumps context on failure, clears state. */
    @After(order = 10)
    public void afterScenario(Scenario scenario) {
        if (scenario.isFailed()) {
            log.error("SCENARIO FAILED: {}", scenario.getName());
            String sanitizedContext = buildSanitizedContextDump();
            scenario.attach(sanitizedContext, "text/plain", "Final Context Dump");
            log.error("Context dump: {}", sanitizedContext);
        } else {
            log.info("SCENARIO PASSED: {}", scenario.getName());
        }
        ctx.clear();
    }

    private String buildFailureDump() {
        Object response = ctx.get("response");
        if (response == null) return "No response captured";
        return "Last response captured — see HTTP Request/Response attachment above";
    }

    private String buildSanitizedContextDump() {
        Map<String, Object> snapshot = ctx.snapshot();
        StringBuilder sb = new StringBuilder("Scenario Context:\n");
        snapshot.forEach((k, v) -> {
            if (k.toLowerCase().contains("token") || k.toLowerCase().contains("secret")) {
                sb.append(k).append(" = ***\n");
            } else {
                sb.append(k).append(" = ").append(v).append("\n");
            }
        });
        return sb.toString();
    }
}
