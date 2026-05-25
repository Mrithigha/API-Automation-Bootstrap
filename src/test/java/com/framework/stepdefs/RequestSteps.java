package com.framework.stepdefs;

import com.framework.client.ApiClient;
import com.framework.context.ScenarioContext;
import io.cucumber.java.en.When;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;

/**
 * Step definitions for sending HTTP requests.
 */
public class RequestSteps {

    private static final Logger log = LoggerFactory.getLogger(RequestSteps.class);

    private final ScenarioContext ctx;

    public RequestSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    /** Sends a request using whatever state is currently in the context. */
    @When("I send a {word} request to {string}")
    public void iSendRequest(String method, String endpoint) {
        dispatch(method, endpoint);
    }

    /** Sends a request with a single path parameter added to context. */
    @When("I send a {word} request to {string} with path param {string} as {string}")
    public void iSendRequestWithPathParam(String method, String endpoint, String name, String value) {
        if (ctx.getPathParams() == null) ctx.setPathParams(new HashMap<>());
        ctx.getPathParams().put(name, value);
        dispatch(method, endpoint);
    }

    /** Sends a request with a single query parameter added to context. */
    @When("I send a {word} request to {string} with query param {string} as {string}")
    public void iSendRequestWithQueryParam(String method, String endpoint, String name, String value) {
        if (ctx.getQueryParams() == null) ctx.setQueryParams(new HashMap<>());
        ctx.getQueryParams().put(name, value);
        dispatch(method, endpoint);
    }

    /** Sends a request using the payload currently staged in context. */
    @When("I send a {word} request to {string} with the prepared payload")
    public void iSendRequestWithPreparedPayload(String method, String endpoint) {
        dispatch(method, endpoint);
    }

    private void dispatch(String method, String endpoint) {
        ApiClient client = new ApiClient(ctx);
        switch (method.toUpperCase()) {
            case "GET"    -> client.get(endpoint);
            case "POST"   -> client.post(endpoint);
            case "PUT"    -> client.put(endpoint);
            case "PATCH"  -> client.patch(endpoint);
            case "DELETE" -> client.delete(endpoint);
            default -> throw new IllegalArgumentException("Unsupported HTTP method: " + method);
        }
    }
}
