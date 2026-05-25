package com.framework.stepdefs;

import com.framework.constants.FrameworkConstants;
import com.framework.context.ScenarioContext;
import io.cucumber.java.en.Given;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Step definitions for general scenario setup.
 */
public class CommonSteps {

    private static final Logger log = LoggerFactory.getLogger(CommonSteps.class);

    private final ScenarioContext ctx;

    public CommonSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    /**
     * Sets the active service name in context so steps know which payload/schema folder to use.
     */
    @Given("I am testing the {string} service")
    public void iAmTestingTheService(String service) {
        log.info("Testing service: {}", service);
        ctx.set(FrameworkConstants.CTX_SERVICE, service);
    }

    /**
     * Records the dot-path to the test data set that subsequent steps may reference.
     */
    @Given("the test data set is {string}")
    public void theTestDataSetIs(String dataSetPath) {
        log.debug("Test data set path: {}", dataSetPath);
        ctx.set("testDataSetPath", dataSetPath);
    }
}
