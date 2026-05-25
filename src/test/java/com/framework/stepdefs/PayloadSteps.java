package com.framework.stepdefs;

import com.framework.context.ScenarioContext;
import com.framework.utils.BlocklistedCharsProvider;
import com.framework.utils.PayloadBuilder;
import com.framework.utils.TestDataReader;
import io.cucumber.java.en.Given;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Step definitions for request payload construction and mutation.
 */
public class PayloadSteps {

    private static final Logger log = LoggerFactory.getLogger(PayloadSteps.class);

    private final ScenarioContext ctx;

    public PayloadSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    /** Loads a payload JSON into context. Service and file are slash-separated: "users/create_user". */
    @Given("I load the payload from {string}")
    public void iLoadThePayloadFrom(String serviceAndFile) {
        String[] parts = serviceAndFile.split("/", 2);
        Map<String, Object> payload = PayloadBuilder.loadPayload(parts[0], parts[1]);
        ctx.setPayload(payload);
        log.debug("Loaded payload: {}", serviceAndFile);
    }

    /** Overwrites a field in the staged payload with a literal value. */
    @Given("I update the field {string} in the request body with {string}")
    public void iUpdateField(String jsonPath, String value) {
        PayloadBuilder.updateField(ctx.getPayload(), jsonPath, value);
    }

    /** Overwrites a field in the staged payload with a value resolved from test data. */
    @Given("I update the field {string} in the request body with value from test data {string}")
    public void iUpdateFieldFromTestData(String jsonPath, String testDataPath) {
        Object value = TestDataReader.get(testDataPath);
        PayloadBuilder.updateField(ctx.getPayload(), jsonPath, value);
    }

    /** Removes a field from the staged payload. */
    @Given("I remove the field {string} from the request body")
    public void iRemoveField(String jsonPath) {
        PayloadBuilder.removeField(ctx.getPayload(), jsonPath);
    }

    /** Sets a field to an empty string (blank value). */
    @Given("I send a blank value for the field {string} in the request body")
    public void iSendBlankValueForField(String jsonPath) {
        PayloadBuilder.updateField(ctx.getPayload(), jsonPath, "");
    }

    /** Sets a field to JSON null. */
    @Given("I send a null value for the field {string} in the request body")
    public void iSendNullValueForField(String jsonPath) {
        PayloadBuilder.updateField(ctx.getPayload(), jsonPath, null);
    }

    /** Sets a field to a blocklisted character value by type name. */
    @Given("I send blocklisted chars of type {string} for the field {string} in the request body")
    public void iSendBlocklistedCharsForField(String type, String jsonPath) {
        String value = BlocklistedCharsProvider.fromName(type).getValue();
        PayloadBuilder.updateField(ctx.getPayload(), jsonPath, value);
    }
}
