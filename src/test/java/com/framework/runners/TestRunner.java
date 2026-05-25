package com.framework.runners;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.DataProvider;

/**
 * TestNG-based Cucumber test runner.
 * Tags are overridable at runtime via {@code -Dcucumber.filter.tags}.
 * Parallel execution is enabled through the DataProvider override.
 */
@CucumberOptions(
        features = "src/test/resources/features",
        glue = {"com.framework.stepdefs", "com.framework.hooks"},
        plugin = {
                "pretty",
                "html:target/cucumber-reports/cucumber.html",
                "json:target/cucumber-reports/cucumber.json",
                "com.aventstack.extentreports.cucumber.adapter.ExtentCucumberAdapter:"
        },
        monochrome = true,
        tags = "@smoke or @regression"
)
public class TestRunner extends AbstractTestNGCucumberTests {

    /** Enable parallel scenario execution by returning a parallel data provider. */
    @Override
    @DataProvider(parallel = true)
    public Object[][] scenarios() {
        return super.scenarios();
    }
}
