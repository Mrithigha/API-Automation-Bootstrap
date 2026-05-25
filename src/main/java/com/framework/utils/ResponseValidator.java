package com.framework.utils;

import com.framework.constants.FrameworkConstants;
import io.restassured.response.Response;
import org.assertj.core.api.Assertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Assertion helpers for HTTP responses.
 * All methods throw {@link AssertionError} (via AssertJ) on failure.
 */
public final class ResponseValidator {

    private static final Logger log = LoggerFactory.getLogger(ResponseValidator.class);

    private ResponseValidator() {}

    /** Asserts the response status code matches the expected value. */
    public static void verifyStatusCode(Response response, int expected) {
        int actual = response.getStatusCode();
        log.debug("Verifying status code: expected={}, actual={}", expected, actual);
        Assertions.assertThat(actual)
                .as("HTTP status code")
                .isEqualTo(expected);
    }

    /** Asserts the response body contains a field at the given JsonPath with the expected value. */
    public static void verifyResponseContainsField(Response response, String jsonPath, Object expectedValue) {
        Object actual = response.jsonPath().get(jsonPath);
        log.debug("Verifying field '{}': expected='{}', actual='{}'", jsonPath, expectedValue, actual);
        Assertions.assertThat(String.valueOf(actual))
                .as("Response field [%s]", jsonPath)
                .isEqualTo(String.valueOf(expectedValue));
    }

    /** Asserts the response body contains a field at the given JsonPath (value may be anything). */
    public static void verifyFieldExists(Response response, String jsonPath) {
        Object value = response.jsonPath().get(jsonPath);
        log.debug("Verifying field '{}' exists: {}", jsonPath, value);
        Assertions.assertThat(value)
                .as("Field [%s] should exist in response", jsonPath)
                .isNotNull();
    }

    /**
     * Asserts the type of the field at the given JsonPath.
     *
     * @param type one of: string, int, boolean, array, object
     */
    public static void verifyFieldType(Response response, String jsonPath, String type) {
        Object value = response.jsonPath().get(jsonPath);
        log.debug("Verifying type of '{}': expected='{}', actual='{}'", jsonPath, type, value == null ? "null" : value.getClass().getSimpleName());
        switch (type.toLowerCase()) {
            case "string"  -> Assertions.assertThat(value).as("Field [%s] type", jsonPath).isInstanceOf(String.class);
            case "int", "integer" -> Assertions.assertThat(value).as("Field [%s] type", jsonPath).isInstanceOf(Integer.class);
            case "boolean" -> Assertions.assertThat(value).as("Field [%s] type", jsonPath).isInstanceOf(Boolean.class);
            case "array"   -> Assertions.assertThat(value).as("Field [%s] type", jsonPath).isInstanceOf(List.class);
            case "object"  -> Assertions.assertThat(value).as("Field [%s] type", jsonPath).isInstanceOf(java.util.Map.class);
            default -> throw new IllegalArgumentException("Unsupported type assertion: " + type);
        }
    }

    /** Asserts the array at the given JsonPath has the expected size. */
    public static void verifyArraySize(Response response, String jsonPath, int expectedSize) {
        List<?> list = response.jsonPath().getList(jsonPath);
        log.debug("Verifying array size at '{}': expected={}, actual={}", jsonPath, expectedSize, list == null ? "null" : list.size());
        Assertions.assertThat(list)
                .as("Array [%s] size", jsonPath)
                .isNotNull()
                .hasSize(expectedSize);
    }

    /**
     * Asserts the response contains an error envelope with the given code and message.
     * Field paths are defined in {@link FrameworkConstants#ERROR_CODE_FIELD} and
     * {@link FrameworkConstants#ERROR_MESSAGE_FIELD}.
     */
    public static void verifyErrorMessage(Response response, String expectedCode, String expectedMessage) {
        String actualCode = response.jsonPath().getString(FrameworkConstants.ERROR_CODE_FIELD);
        String actualMessage = response.jsonPath().getString(FrameworkConstants.ERROR_MESSAGE_FIELD);
        log.debug("Verifying error: code='{}', message='{}'", expectedCode, expectedMessage);
        Assertions.assertThat(actualCode)
                .as("Error code")
                .isEqualTo(expectedCode);
        Assertions.assertThat(actualMessage)
                .as("Error message")
                .isEqualTo(expectedMessage);
    }

    /** Asserts the response time is below the given threshold in milliseconds. */
    public static void verifyResponseTime(Response response, long maxMs) {
        long actual = response.getTime();
        log.debug("Verifying response time: max={}ms, actual={}ms", maxMs, actual);
        Assertions.assertThat(actual)
                .as("Response time (ms)")
                .isLessThanOrEqualTo(maxMs);
    }

    /** Asserts a response header has the expected value. */
    public static void verifyHeaderInResponse(Response response, String headerName, String expectedValue) {
        String actual = response.getHeader(headerName);
        log.debug("Verifying header '{}': expected='{}', actual='{}'", headerName, expectedValue, actual);
        Assertions.assertThat(actual)
                .as("Response header [%s]", headerName)
                .isEqualTo(expectedValue);
    }

    /** Validates the response body against a JSON schema. Delegates to {@link SchemaValidator}. */
    public static void verifyResponseMatchesSchema(Response response, String schemaPath) {
        SchemaValidator.validate(response, schemaPath);
    }
}
