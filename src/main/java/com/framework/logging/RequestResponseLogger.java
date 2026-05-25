package com.framework.logging;

import com.framework.constants.FrameworkConstants;
import com.framework.utils.JsonUtils;
import io.cucumber.java.Scenario;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RestAssured filter that logs the full request and response.
 * Masks sensitive headers (Authorization, Cookie, X-Api-Key).
 * Truncates bodies over 10 KB unless {@code -Dlog.full.body=true}.
 * Also attaches the log entry to the current Cucumber scenario for Extent Reports.
 */
public class RequestResponseLogger implements Filter {

    private static final Logger log = LoggerFactory.getLogger(FrameworkConstants.REQUEST_RESPONSE_LOGGER);
    private static final Set<String> MASKED_HEADERS =
            Arrays.stream(FrameworkConstants.MASKED_HEADERS)
                    .map(String::toLowerCase)
                    .collect(Collectors.toSet());

    private final Scenario scenario;
    private final boolean loggingEnabled;

    public RequestResponseLogger(Scenario scenario, boolean loggingEnabled) {
        this.scenario = scenario;
        this.loggingEnabled = loggingEnabled;
    }

    @Override
    public Response filter(FilterableRequestSpecification requestSpec,
                           FilterableResponseSpecification responseSpec,
                           FilterContext ctx) {

        String requestLog = buildRequestLog(requestSpec);
        Response response = ctx.next(requestSpec, responseSpec);
        String responseLog = buildResponseLog(response);

        String combined = requestLog + "\n" + responseLog + "\n" + "=".repeat(80);

        if (loggingEnabled) {
            log.debug("{}", combined);
        }
        if (scenario != null) {
            scenario.attach(combined, "text/plain", "HTTP Request/Response");
        }

        return response;
    }

    private String buildRequestLog(FilterableRequestSpecification req) {
        StringBuilder sb = new StringBuilder();
        sb.append("=".repeat(80)).append("\n");
        sb.append("REQUEST\n");
        sb.append(req.getMethod()).append(" ").append(req.getURI()).append("\n");
        req.getHeaders().forEach(h -> {
            String headerName = h.getName();
            String headerValue = MASKED_HEADERS.contains(headerName.toLowerCase()) ? "***" : h.getValue();
            sb.append(headerName).append(": ").append(headerValue).append("\n");
        });
        if (req.getBody() != null) {
            sb.append("Body:\n").append(truncateBody(JsonUtils.prettyPrint(req.getBody().toString()))).append("\n");
        }
        return sb.toString();
    }

    private String buildResponseLog(Response response) {
        StringBuilder sb = new StringBuilder();
        sb.append("RESPONSE\n");
        sb.append("Status: ").append(response.getStatusCode()).append(" ").append(response.getStatusLine()).append("\n");
        sb.append("Time: ").append(response.getTime()).append(" ms\n");
        response.getHeaders().forEach(h -> sb.append(h.getName()).append(": ").append(h.getValue()).append("\n"));
        String body = response.getBody().asString();
        if (body != null && !body.isBlank()) {
            sb.append("Body:\n").append(truncateBody(JsonUtils.prettyPrint(body))).append("\n");
        }
        return sb.toString();
    }

    private String truncateBody(String body) {
        boolean fullLog = Boolean.parseBoolean(System.getProperty(FrameworkConstants.SYSPROP_LOG_FULL_BODY, "false"));
        if (!fullLog && body != null && body.length() > FrameworkConstants.MAX_LOG_BODY_BYTES) {
            return body.substring(0, FrameworkConstants.MAX_LOG_BODY_BYTES) + "\n[truncated]";
        }
        return body;
    }
}
