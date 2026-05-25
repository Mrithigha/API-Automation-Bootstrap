package com.framework.stepdefs;

import com.framework.constants.FrameworkConstants;
import com.framework.context.ScenarioContext;
import com.framework.utils.HeaderManager;
import io.cucumber.java.en.Given;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Step definitions specific to negative / security test scenarios.
 */
public class NegativeTestingSteps {

    private static final Logger log = LoggerFactory.getLogger(NegativeTestingSteps.class);

    private final ScenarioContext ctx;

    public NegativeTestingSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    /** Removes the Authorization header so the request is sent without authentication. */
    @Given("I send the request without authentication")
    public void iSendRequestWithoutAuthentication() {
        HeaderManager.clearAuth(ctx);
        log.debug("Authentication header removed for negative test");
    }

    /** Sets an obviously invalid bearer token. */
    @Given("I send the request with an invalid token")
    public void iSendRequestWithInvalidToken() {
        HeaderManager.set(ctx, FrameworkConstants.AUTHORIZATION_HEADER,
                FrameworkConstants.INVALID_TOKEN_VALUE);
        log.debug("Invalid token set for negative test");
    }

    /** Sets a token that simulates an expired bearer token. */
    @Given("I send the request with an expired token")
    public void iSendRequestWithExpiredToken() {
        HeaderManager.set(ctx, FrameworkConstants.AUTHORIZATION_HEADER,
                FrameworkConstants.EXPIRED_TOKEN_VALUE);
        log.debug("Expired token set for negative test");
    }
}
