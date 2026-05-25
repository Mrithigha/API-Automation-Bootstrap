package com.framework.utils;

import com.framework.constants.FrameworkConstants;
import io.restassured.module.jsv.JsonSchemaValidator;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Thin wrapper around RestAssured's {@link JsonSchemaValidator} for JSON Schema validation.
 */
public final class SchemaValidator {

    private static final Logger log = LoggerFactory.getLogger(SchemaValidator.class);

    private SchemaValidator() {}

    /**
     * Validates the response body against a JSON schema loaded from the classpath.
     *
     * @param response   the HTTP response to validate
     * @param schemaPath relative path within {@code schemas/} (e.g. "users/user_response_schema.json")
     */
    public static void validate(Response response, String schemaPath) {
        String fullPath = FrameworkConstants.SCHEMAS_BASE_PATH + schemaPath;
        log.debug("Validating response against schema: {}", fullPath);
        response.then().assertThat()
                .body(JsonSchemaValidator.matchesJsonSchemaInClasspath(fullPath));
        log.debug("Schema validation passed for: {}", fullPath);
    }
}
