package com.framework.stepdefs;

import com.framework.constants.FrameworkConstants;
import com.framework.context.ScenarioContext;
import com.framework.utils.ResponseValidator;
import io.cucumber.java.en.Then;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Step definitions for asserting HTTP response properties.
 */
public class ResponseValidationSteps {

    private static final Logger log = LoggerFactory.getLogger(ResponseValidationSteps.class);

    private final ScenarioContext ctx;

    public ResponseValidationSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    @Then("the response status code should be {int}")
    public void theResponseStatusCodeShouldBe(int expectedCode) {
        ResponseValidator.verifyStatusCode(getResponse(), expectedCode);
    }

    @Then("the response should contain field {string} with value {string}")
    public void theResponseShouldContainFieldWithValue(String jsonPath, String expectedValue) {
        ResponseValidator.verifyResponseContainsField(getResponse(), jsonPath, expectedValue);
    }

    @Then("the response should contain field {string}")
    public void theResponseShouldContainField(String jsonPath) {
        ResponseValidator.verifyFieldExists(getResponse(), jsonPath);
    }

    @Then("the response field {string} should be of type {string}")
    public void theResponseFieldShouldBeOfType(String jsonPath, String type) {
        ResponseValidator.verifyFieldType(getResponse(), jsonPath, type);
    }

    @Then("the response array {string} should have size {int}")
    public void theResponseArrayShouldHaveSize(String jsonPath, int size) {
        ResponseValidator.verifyArraySize(getResponse(), jsonPath, size);
    }

    @Then("the response should contain error code {string} and message {string}")
    public void theResponseShouldContainErrorCodeAndMessage(String errorCode, String errorMessage) {
        ResponseValidator.verifyErrorMessage(getResponse(), errorCode, errorMessage);
    }

    @Then("the response time should be less than {int} ms")
    public void theResponseTimeShouldBeLessThan(int maxMs) {
        ResponseValidator.verifyResponseTime(getResponse(), maxMs);
    }

    @Then("the response header {string} should be {string}")
    public void theResponseHeaderShouldBe(String headerName, String expectedValue) {
        ResponseValidator.verifyHeaderInResponse(getResponse(), headerName, expectedValue);
    }

    @Then("the response should match schema {string}")
    public void theResponseShouldMatchSchema(String schemaPath) {
        ResponseValidator.verifyResponseMatchesSchema(getResponse(), schemaPath);
    }

    private Response getResponse() {
        Response response = (Response) ctx.get(FrameworkConstants.CTX_RESPONSE);
        if (response == null) {
            throw new IllegalStateException("No response found in context. Was a request step executed?");
        }
        return response;
    }
}
