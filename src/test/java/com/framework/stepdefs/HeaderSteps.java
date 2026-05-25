package com.framework.stepdefs;

import com.framework.context.ScenarioContext;
import com.framework.utils.HeaderManager;
import com.framework.utils.TokenManager;
import io.cucumber.java.en.Given;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Step definitions for HTTP request header manipulation.
 */
public class HeaderSteps {

    private static final Logger log = LoggerFactory.getLogger(HeaderSteps.class);

    private final ScenarioContext ctx;

    public HeaderSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    /** Sets a header to a literal string value. */
    @Given("I set the header {string} to {string}")
    public void iSetHeader(String name, String value) {
        HeaderManager.set(ctx, name, value);
    }

    /** Removes a header from the context. */
    @Given("I remove the header {string}")
    public void iRemoveHeader(String name) {
        HeaderManager.remove(ctx, name);
    }

    /** Sets a header to an empty string. */
    @Given("I send a blank value for the header {string}")
    public void iSendBlankHeader(String name) {
        HeaderManager.set(ctx, name, "");
    }

    /** Removes a header (null semantics — header absent from request). */
    @Given("I send a null value for the header {string}")
    public void iSendNullHeader(String name) {
        HeaderManager.remove(ctx, name);
    }

    /** Sets a header to a blocklisted character value. */
    @Given("I send blocklisted chars of type {string} for the header {string}")
    public void iSendBlocklistedCharsForHeader(String type, String name) {
        HeaderManager.setBlocklistedHeader(ctx, name, type);
    }

    /** Fetches and applies a valid auth token to the Authorization header. */
    @Given("I set the auth token")
    public void iSetAuthToken() {
        String token = TokenManager.getToken();
        HeaderManager.setAuthToken(ctx, token);
        log.debug("Auth token applied to request headers");
    }
}
