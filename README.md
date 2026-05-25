# API Automation Framework

## 1. What This Framework Is

This is a BDD API test automation framework built on RestAssured 5.4, Cucumber 7.15, and TestNG 7.9, compiled for Java 17 with Maven as the build tool. It provides a structured, opinionated skeleton for writing HTTP API tests in plain English (Gherkin), with built-in environment switching, request/response logging, JSON schema validation, negative-test helpers, and HTML reporting via ExtentReports. The framework is designed so that adding a new endpoint test requires nothing more than a payload JSON file, a feature file, and optional test data entries — no new Java code unless you need a step that does not already exist.

---

## 2. Prerequisites

| Requirement | Minimum version |
|---|---|
| Java (JDK) | 17 |
| Maven | 3.9+ |
| IDE (recommended) | IntelliJ IDEA with the Cucumber for Java plugin |

Verify your installation:

```
java -version
# Expected: openjdk version "17.x.x" or similar

mvn -v
# Expected: Apache Maven 3.9.x
```

If either command is not found, install the missing tool and ensure it is on your system `PATH` before continuing.

---

## 3. Clone and First Run

```bash
git clone <repository-url>
cd API-Automation-Bootstrap
mvn test
```

Expected output (abbreviated):

```
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

The first run downloads all Maven dependencies (~200 MB) and executes the sample smoke and regression scenarios against `https://jsonplaceholder.typicode.com`.

---

## 4. Project Layout

```
API-Automation-Bootstrap/
├── pom.xml                              # Maven build, dependency versions
├── testng.xml                           # TestNG suite config (parallel, thread-count)
│
├── src/main/java/com/framework/
│   ├── client/
│   │   ├── ApiClient.java               # HTTP methods: get/post/put/patch/delete
│   │   └── RequestSpecBuilder.java      # Assembles RestAssured RequestSpecification
│   ├── config/
│   │   ├── ConfigManager.java           # Enum singleton; loads properties files
│   │   └── EnvironmentConfig.java       # Typed value object for resolved config
│   ├── constants/
│   │   └── FrameworkConstants.java      # All hardcoded strings (CTX_* keys, props, etc.)
│   ├── context/
│   │   └── ScenarioContext.java         # Per-scenario shared state (PicoContainer)
│   ├── logging/
│   │   └── RequestResponseLogger.java   # RestAssured Filter; masks & truncates logs
│   └── utils/
│       ├── BlocklistedCharsProvider.java # Enum of boundary-condition strings
│       ├── DateUtils.java
│       ├── FileUtils.java               # Classpath resource loading
│       ├── HeaderManager.java           # Mutates headers in ScenarioContext
│       ├── JsonUtils.java               # Jackson serialise/deserialise helpers
│       ├── PayloadBuilder.java          # Load + mutate JSON payloads (JsonPath)
│       ├── ResponseValidator.java       # AssertJ-based assertion helpers
│       ├── RetryUtils.java              # Retry-with-delay for flaky calls
│       ├── SchemaValidator.java         # JSON Schema validation wrapper
│       ├── TestDataReader.java          # Reads testdata.json; resolves ${placeholders}
│       └── TokenManager.java           # OAuth2 client-credentials token cache
│
├── src/main/resources/
│   ├── config/
│   │   ├── application.master           # Sets the default active env (env=qa)
│   │   ├── app.dev.properties
│   │   ├── app.qa.properties
│   │   ├── app.stage.properties
│   │   └── app.prod.properties
│   ├── extent.properties                # Extent report output path
│   └── logback.xml                      # Logging appenders
│
├── src/test/java/com/framework/
│   ├── hooks/
│   │   └── Hooks.java                   # @Before / @After / @AfterStep lifecycle
│   ├── runners/
│   │   └── TestRunner.java              # @CucumberOptions; parallel DataProvider
│   └── stepdefs/
│       ├── AuthSteps.java
│       ├── CommonSteps.java
│       ├── HeaderSteps.java
│       ├── NegativeTestingSteps.java
│       ├── PayloadSteps.java
│       ├── RequestSteps.java
│       └── ResponseValidationSteps.java
│
└── src/test/resources/
    ├── features/sample/
    │   ├── users_get.feature
    │   └── users_create.feature
    ├── payloads/users/
    │   ├── create_user.json
    │   └── update_user.json
    ├── schemas/users/
    │   └── user_response_schema.json
    └── testdata/
        └── testdata.json
```

---

## 5. Switching Environments

**Option A — edit the master config (default environment for all runs):**

Open `src/main/resources/config/application.master` and change the value:

```properties
env=stage
```

Available environments: `dev`, `qa`, `stage`, `prod`. Each maps to a file named `app.<env>.properties` under the same `config/` folder.

**Option B — pass a system property at runtime (overrides the master file):**

```bash
mvn test -Denv=stage
```

The system property always wins. You do not need to touch any file.

To add a new environment (for example, `uat`), create `src/main/resources/config/app.uat.properties` with at minimum a `base.uri` key, then pass `-Denv=uat`.

---

## 6. Adding a New Endpoint Test

The following example adds a POST test for a hypothetical `/orders` endpoint.

**Step 1 — create the payload JSON**

Create `src/test/resources/payloads/orders/create_order.json`:

```json
{
  "productId": "PROD-001",
  "quantity": 1,
  "shippingAddress": {
    "line1": "1 Infinite Loop",
    "city": "Cupertino",
    "country": "US"
  }
}
```

**Step 2 — add test data (optional)**

Open `src/test/resources/testdata/testdata.json` and add an `orders` block:

```json
"orders": {
  "credentials": {
    "standardUser": { "username": "user@example.com", "password": "pass" }
  }
}
```

Use `${randomEmail}`, `${randomUUID}`, or other supported placeholders as values where you want generated data.

**Step 3 — create the feature file**

Create `src/test/resources/features/orders/orders_create.feature`:

```gherkin
@regression @orders
Feature: Orders API - POST endpoints

  Background:
    Given I am testing the "orders" service
    And I am authenticated as "standardUser"
    And I load the payload from "orders/create_order"

  @positive @smoke
  Scenario: Create order with valid payload returns 201
    When I send a POST request to "/orders" with the prepared payload
    Then the response status code should be 201
    And the response should contain field "id"
```

**Step 4 — run with your tag**

```bash
mvn test -Dcucumber.filter.tags="@orders"
```

No new Java code is needed if you only use existing step definitions.

---

## 7. Running Tests

| Command | What it does |
|---|---|
| `mvn test` | Runs all scenarios tagged `@smoke or @regression` (default in `TestRunner`) |
| `mvn test -Denv=qa` | Runs against the QA environment |
| `mvn test -Denv=stage` | Runs against the Stage environment |
| `mvn test -Dcucumber.filter.tags="@smoke"` | Runs only smoke scenarios |
| `mvn test -Dcucumber.filter.tags="@regression"` | Runs all regression scenarios |
| `mvn test -Dcucumber.filter.tags="@positive"` | Runs positive scenarios only |
| `mvn test -Dcucumber.filter.tags="@negative"` | Runs negative scenarios only |
| `mvn test -Dcucumber.filter.tags="@smoke and @users"` | Combines two tags (AND) |
| `mvn test -Dcucumber.filter.tags="@smoke or @orders"` | Combines two tags (OR) |
| `mvn test -Dlog.request.response=false` | Suppresses HTTP log attachments in reports |
| `mvn test -Dauth.token=<value>` | Supplies a pre-fetched token; skips token endpoint call |

Tags are filtered by the Maven Surefire plugin passing `cucumber.filter.tags` as a system property to `TestRunner`.

---

## 8. Where to Find Reports

After any `mvn test` run, three report locations are available:

| Report | Path | Notes |
|---|---|---|
| Extent HTML report | `target/extent-reports/index.html` | Rich interactive dashboard; includes request/response attachments per scenario |
| Cucumber HTML report | `target/cucumber-reports/cucumber.html` | Built-in Cucumber report |
| Cucumber JSON report | `target/cucumber-reports/cucumber.json` | Machine-readable; useful for CI dashboards |
| Framework log | `target/logs/api-tests.log` | All INFO/DEBUG framework messages; rolls daily |
| HTTP request/response log | `target/logs/http.log` | Every request and response body; rolls daily; kept for 7 days |

Open `target/extent-reports/index.html` directly in a browser. No web server is required.

---

## 9. Writing Your First Negative Test

A negative test verifies that the API rejects bad input or unauthorised access. The framework provides purpose-built steps for the most common cases.

```gherkin
@negative @users
Scenario: Create user with SQL injection in email returns 400
  Given I am testing the "users" service
  And I load the payload from "users/create_user"
  And I send blocklisted chars of type "SQL_INJECTION" for the field "email" in the request body
  When I send a POST request to "/users" with the prepared payload
  Then the response status code should be 400
```

The `"SQL_INJECTION"` value resolves to `' OR '1'='1` at runtime via `BlocklistedCharsProvider`. Other available types include `EMPTY`, `NULL`, `BLANK_SPACES`, `XSS`, `UNICODE_CONTROL`, `EMOJI`, `VERY_LONG_STRING`, `SPECIAL_CHARS`, and `LEADING_TRAILING_SPACES`.

---

## 10. Troubleshooting

**Cannot find payload: `IllegalArgumentException: Classpath resource not found: payloads/orders/create_order.json`**

The file path passed to `I load the payload from "..."` uses the format `<folder>/<filename>` without the `.json` extension. Check that the file exists under `src/test/resources/payloads/` and that the folder and filename are spelled correctly and match the Gherkin string exactly (case-sensitive).

**Environment not loading: `IllegalStateException: Environment config not found: config/app.uat.properties`**

You passed `-Denv=uat` but the properties file does not exist. Create `src/main/resources/config/app.uat.properties` with at minimum `base.uri=<url>`.

**Token 401: `RuntimeException: Token fetch failed with status 401`**

The `auth.client.id` or `auth.client.secret` in the active environment's properties file is blank or wrong. Either populate those keys or supply a pre-fetched token with `-Dauth.token=<Bearer value>` to bypass the token endpoint entirely.

**Schema mismatch: `AssertionError: 1 expectation failed. ... does not match the JSON schema`**

The response structure from the API does not match the schema in `src/test/resources/schemas/`. Open the schema file and compare it against the actual response body in `target/extent-reports/index.html`. Either the API changed its response shape, or the schema needs updating to match the actual contract.

---

## 11. Contributing

**File naming**

- Feature files: `<resource>_<verb>.feature` (for example, `orders_create.feature`, `orders_get.feature`).
- Payload files: `<verb>_<resource>.json` (for example, `create_order.json`, `update_order.json`).
- Schema files: `<resource>_response_schema.json`.

**Tag naming**

Every scenario must carry at least one suite tag (`@smoke` or `@regression`), one polarity tag (`@positive` or `@negative`), and one service tag (for example, `@orders`). Add `@auth` when the `@Before(value = "@auth")` hook should auto-inject a token before the scenario runs.

**Where to add step definitions**

Match the step to the correct class:
- Setup and service name: `CommonSteps`
- Authentication: `AuthSteps` or `NegativeTestingSteps`
- Header manipulation: `HeaderSteps`
- Payload construction and mutation: `PayloadSteps`
- HTTP dispatch: `RequestSteps`
- Response assertions: `ResponseValidationSteps`

Only create a new step definition class if you are adding a conceptually distinct category of steps (for example, a dedicated `GraphQLSteps` class).

**When to add a utility vs extend an existing one**

Add a new method to an existing utility class (such as `ResponseValidator` or `PayloadBuilder`) when the logic fits within that class's single responsibility. Create a new utility class only when you need a capability that does not belong to any existing class — for example, a `CsvDataReader` for CSV-based test data. Never put assertion logic in a utility class that is also used by production-side main code; assertion helpers live only in `ResponseValidator`.
