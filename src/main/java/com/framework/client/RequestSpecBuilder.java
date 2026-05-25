package com.framework.client;

import com.framework.config.ConfigManager;
import com.framework.constants.FrameworkConstants;
import com.framework.context.ScenarioContext;
import com.framework.logging.RequestResponseLogger;
import com.framework.utils.PayloadBuilder;
import io.cucumber.java.Scenario;
import io.restassured.RestAssured;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

/**
 * Assembles a fully configured RestAssured {@link RequestSpecification} from
 * {@link ScenarioContext} state and framework config.
 */
public class RequestSpecBuilder {

    private RequestSpecBuilder() {}

    /**
     * Builds a {@link RequestSpecification} by merging base config, scenario headers,
     * params, and body.
     *
     * @param ctx      the current scenario context
     * @param scenario the Cucumber scenario (for log attachment)
     * @return a fully configured request spec
     */
    public static RequestSpecification build(ScenarioContext ctx, Scenario scenario) {
        ConfigManager cfg = ConfigManager.INSTANCE;
        boolean loggingEnabled = cfg.isRequestResponseLoggingEnabled();

        RequestSpecification spec = RestAssured.given()
                .baseUri(cfg.getBaseUri())
                .basePath(cfg.getBasePath())
                .filter(new RequestResponseLogger(scenario, loggingEnabled));

        applyHeaders(spec, ctx);
        applyPathParams(spec, ctx);
        applyQueryParams(spec, ctx);
        applyBody(spec, ctx);

        return spec;
    }

    private static void applyHeaders(RequestSpecification spec, ScenarioContext ctx) {
        Map<String, String> headers = ctx.getHeaders();
        if (headers != null && !headers.isEmpty()) {
            spec.headers(headers);
        }
    }

    private static void applyPathParams(RequestSpecification spec, ScenarioContext ctx) {
        Map<String, String> pathParams = ctx.getPathParams();
        if (pathParams != null && !pathParams.isEmpty()) {
            spec.pathParams(pathParams);
        }
    }

    private static void applyQueryParams(RequestSpecification spec, ScenarioContext ctx) {
        Map<String, String> queryParams = ctx.getQueryParams();
        if (queryParams != null && !queryParams.isEmpty()) {
            spec.queryParams(queryParams);
        }
    }

    private static void applyBody(RequestSpecification spec, ScenarioContext ctx) {
        Map<String, Object> payload = ctx.getPayload();
        if (payload != null && !payload.isEmpty()) {
            spec.body(PayloadBuilder.toJsonString(payload));
        }
    }
}
