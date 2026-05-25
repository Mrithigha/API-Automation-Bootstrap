package com.framework.client;

import com.framework.constants.FrameworkConstants;
import com.framework.context.ScenarioContext;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Central HTTP client that delegates to RestAssured.
 * Builds specs via {@link RequestSpecBuilder}, executes the call, stores the
 * {@link Response} back into {@link ScenarioContext}.
 * The Cucumber Scenario reference is read from the context (stored by Hooks).
 */
public class ApiClient {

    private static final Logger log = LoggerFactory.getLogger(ApiClient.class);

    private final ScenarioContext ctx;

    public ApiClient(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    /** Sends a GET request to the given endpoint. */
    public Response get(String endpoint) {
        return execute("GET", endpoint);
    }

    /** Sends a POST request to the given endpoint. */
    public Response post(String endpoint) {
        return execute("POST", endpoint);
    }

    /** Sends a PUT request to the given endpoint. */
    public Response put(String endpoint) {
        return execute("PUT", endpoint);
    }

    /** Sends a PATCH request to the given endpoint. */
    public Response patch(String endpoint) {
        return execute("PATCH", endpoint);
    }

    /** Sends a DELETE request to the given endpoint. */
    public Response delete(String endpoint) {
        return execute("DELETE", endpoint);
    }

    private Response execute(String method, String endpoint) {
        log.info("Sending {} request to: {}", method, endpoint);
        ctx.set(FrameworkConstants.CTX_METHOD, method);
        ctx.set(FrameworkConstants.CTX_ENDPOINT, endpoint);

        RequestSpecification spec = RequestSpecBuilder.build(ctx, ctx.getScenario());
        Response response = dispatchRequest(spec, method, endpoint);

        ctx.set(FrameworkConstants.CTX_RESPONSE, response);
        log.info("Response status: {}", response.getStatusCode());
        return response;
    }

    private Response dispatchRequest(RequestSpecification spec, String method, String endpoint) {
        return switch (method.toUpperCase()) {
            case "GET"    -> spec.get(endpoint);
            case "POST"   -> spec.post(endpoint);
            case "PUT"    -> spec.put(endpoint);
            case "PATCH"  -> spec.patch(endpoint);
            case "DELETE" -> spec.delete(endpoint);
            default -> throw new IllegalArgumentException("Unsupported HTTP method: " + method);
        };
    }
}
