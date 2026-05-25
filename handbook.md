# Framework Developer Handbook

## 1. Architecture Overview

The following diagram shows how a test scenario flows from the feature file through to the API and back, and where `ScenarioContext` sits relative to each layer.

```
+-------------------------+
|      Feature File       |  Gherkin steps (Given / When / Then)
+------------|------------+
             |
+------------|------------+
|   Cucumber Runner       |  TestRunner extends AbstractTestNGCucumberTests
|   (TestRunner.java)     |  Drives scenario parsing, PicoContainer DI
+------------|------------+
             |  PicoContainer injects ScenarioContext into every step def class
             |
+-----------------------------+        +---------------------------+
|       Step Def Classes      |<------>|    ScenarioContext        |
|  CommonSteps                |        |  Per-scenario state store |
|  AuthSteps                  |        |  Keys: CTX_PAYLOAD,       |
|  HeaderSteps                |        |  CTX_HEADERS,             |
|  PayloadSteps               |        |  CTX_RESPONSE,            |
|  RequestSteps               |        |  CTX_AUTH_TOKEN, etc.     |
|  ResponseValidationSteps    |        +---------------------------+
|  NegativeTestingSteps       |
+-----------------------------+
             |
+------------|------------+
|  Managers & Utils       |  ConfigManager, TokenManager, HeaderManager,
|                         |  PayloadBuilder, TestDataReader, ResponseValidator,
|                         |  SchemaValidator, RetryUtils, DateUtils, JsonUtils,
|                         |  FileUtils, BlocklistedCharsProvider
+------------|------------+
             |
+------------|------------+
|   ApiClient.java        |  get / post / put / patch / delete
+------------|------------+
             |
+------------|------------+
|  RequestSpecBuilder     |  Assembles RestAssured RequestSpecification
|  + RequestResponseLogger|  (Filter: logs, masks headers, attaches to report)
+------------|------------+
             |
+------------|------------+
|   RestAssured           |  HTTP transport layer
+------------|------------+
             |
         (network)
             |
+------------|------------+
|     API Under Test      |
+-------------------------+
```

`ScenarioContext` is the single shared mutable object per scenario. Every step def class and `Hooks` receive the same instance via PicoContainer constructor injection. `ApiClient` and `RequestSpecBuilder` receive it as a parameter, not via injection.

---

## 2. Lifecycle of a Scenario

The lifecycle for a single scenario, in execution order:

1. **PicoContainer instantiation** — Cucumber creates a new `ScenarioContext` and injects it into `Hooks`, all step def classes, and any other class registered with PicoContainer. This happens before any hook runs.

2. **`@Before(order = 10)` — `Hooks.beforeScenario`** — Calls `ctx.clear()` to reset any stale state, then calls `HeaderManager.initDefaults(ctx)` to populate `Content-Type: application/json` and `Accept: application/json`. Calls `RestAssured.reset()` to clear any global RestAssured state. Logs a banner with the scenario name, tags, and active environment.

3. **`@Before(value = "@auth", order = 20)` — `Hooks.beforeAuthScenario`** — Runs only when the scenario carries the `@auth` tag. Calls `TokenManager.getToken()` and stores the result via `HeaderManager.setAuthToken(ctx, token)`. Runs after `beforeScenario` because its `order` is higher.

4. **Steps execute** — Each `Given`/`When`/`Then` step resolves to a method in a step def class. Steps read from and write to `ScenarioContext`.

5. **`@AfterStep` — `Hooks.afterStep`** — After every individual step, checks `scenario.isFailed()`. If the step failed, attaches a failure context dump (noting whether a response was captured) to the Cucumber scenario for inclusion in reports.

6. **`@After(order = 10)` — `Hooks.afterScenario`** — Logs PASSED or FAILED. On failure, calls `ctx.snapshot()` and attaches a sanitised context dump (token and secret values are masked as `***`). Calls `ctx.clear()` at the end regardless of outcome.

---

## 3. ConfigManager Internals

`ConfigManager` is an enum singleton declared as `public enum ConfigManager { INSTANCE; }`. The JVM guarantees that enum instances are initialised exactly once, making this approach thread-safe without any synchronisation block.

**Load order (lowest to highest precedence):**

1. `src/main/resources/config/application.master` — read first. Contains a single key `env=<name>`. If the file is absent, the default environment `"qa"` is used (see `FrameworkConstants.DEFAULT_ENV`).
2. `src/main/resources/config/app.<env>.properties` — loaded based on the environment resolved in step 1. Must contain at minimum `base.uri`.
3. System properties (for example, `-Denv=stage`) — checked before the master file is read. A non-blank value for the `env` system property overrides the master file entirely.

**Key public methods:**

| Method | Returns |
|---|---|
| `getActiveEnv()` | The resolved environment name, e.g. `"stage"` |
| `getBaseUri()` | Value of `base.uri`; throws if missing |
| `getBasePath()` | Value of `base.path`; defaults to `""` |
| `getTimeoutMs()` | Value of `default.timeout.ms`; defaults to `30000` |
| `getRequiredProperty(key)` | Throws `IllegalStateException` if key absent |
| `getProperty(key)` | Returns `null` if key absent |
| `getPropertyOrDefault(key, default)` | Returns `default` if key absent |
| `isRequestResponseLoggingEnabled()` | Checks system property first, then `log.request.response` |

**Adding a new environment:**

Create `src/main/resources/config/app.<newenv>.properties`. No Java change is needed. Run with `-Denv=<newenv>`.

---

## 4. ScenarioContext

`ScenarioContext` is a plain Java class backed by a `ConcurrentHashMap<String, Object>`. PicoContainer creates one instance per scenario and injects the same instance into every class in the glue path (`com.framework.stepdefs`, `com.framework.hooks`) that declares a constructor accepting `ScenarioContext`.

**Why PicoContainer?**

Cucumber's PicoContainer integration automatically satisfies constructor dependencies. No Spring context, no static fields, no manual passing of objects between steps. Each scenario gets its own isolated `ScenarioContext`; there is no cross-scenario state.

**Scope:** One instance per scenario. The instance is created before the first `@Before` hook runs and is eligible for garbage collection after `@After` completes.

**CTX_* key constants (defined in `FrameworkConstants`):**

| Constant | Value | What is stored |
|---|---|---|
| `CTX_REQUEST` | `"request"` | Not currently written; reserved |
| `CTX_RESPONSE` | `"response"` | The RestAssured `Response` object |
| `CTX_PAYLOAD` | `"currentPayload"` | `Map<String, Object>` request body |
| `CTX_HEADERS` | `"currentHeaders"` | `Map<String, String>` request headers |
| `CTX_PATH_PARAMS` | `"currentPathParams"` | `Map<String, String>` path parameters |
| `CTX_QUERY_PARAMS` | `"currentQueryParams"` | `Map<String, String>` query parameters |
| `CTX_ENDPOINT` | `"currentEndpoint"` | Last endpoint string sent |
| `CTX_METHOD` | `"currentMethod"` | Last HTTP method sent |
| `CTX_SERVICE` | `"currentService"` | Service name set by `CommonSteps` |
| `CTX_AUTH_TOKEN` | `"authToken"` | Bearer token string |

**Thread safety during parallel execution:** Each scenario runs in its own thread with its own `ScenarioContext` instance. The `ConcurrentHashMap` backing the store is safe for internal operations, but because each instance is scenario-scoped and not shared across threads, concurrent access to the same instance cannot occur in practice. The `ConcurrentHashMap` is defensive programming, not a requirement.

---

## 5. ApiClient and RequestSpecBuilder

`ApiClient` is the single entry point for HTTP calls from step definitions. It is instantiated inline in `RequestSteps.dispatch`:

```java
ApiClient client = new ApiClient(ctx, scenario);
client.post(endpoint);
```

`ApiClient` stores the method and endpoint into `ScenarioContext` (`CTX_METHOD`, `CTX_ENDPOINT`), delegates spec construction to `RequestSpecBuilder.build(ctx, scenario)`, dispatches the call via RestAssured, stores the resulting `Response` under `CTX_RESPONSE`, and returns it.

**How `RequestSpecBuilder.build` assembles the spec:**

```java
RequestSpecification spec = RestAssured.given()
    .baseUri(cfg.getBaseUri())
    .basePath(cfg.getBasePath())
    .filter(new RequestResponseLogger(scenario, loggingEnabled));

applyHeaders(spec, ctx);    // from ctx.getHeaders()
applyPathParams(spec, ctx); // from ctx.getPathParams()
applyQueryParams(spec, ctx); // from ctx.getQueryParams()
applyBody(spec, ctx);       // PayloadBuilder.toJsonString(ctx.getPayload())
```

The `RequestResponseLogger` is added as a RestAssured `Filter`. Filters run around every request/response cycle, making them the correct hook point for logging, header masking, and Cucumber report attachments.

**Filter chain:** Only one filter is registered — `RequestResponseLogger`. It calls `ctx.next(requestSpec, responseSpec)` to actually dispatch the request, then processes the response before returning it to `ApiClient`.

**Logging hook points:** `RequestResponseLogger` masks `Authorization`, `Cookie`, and `X-Api-Key` header values in logs. Bodies over 10,000 bytes are truncated unless `-Dlog.full.body=true` is passed.

---

## 6. PayloadBuilder

`PayloadBuilder` is a `final` utility class (no instances). All methods are static.

**`loadPayload(String service, String endpoint)`** — constructs the classpath path `payloads/<service>/<endpoint>.json` and delegates to `FileUtils.loadJsonAsMap`. The result is a mutable `Map<String, Object>` stored in `ScenarioContext` via `ctx.setPayload(payload)`.

**`updateField(Map<String, Object> payload, String fieldPath, Object value)`** — uses Jayway JsonPath to navigate and mutate the map. The `fieldPath` can be dot-notation (`address.city`) or a full JsonPath expression (`$.address.city`); the `normaliseJsonPath` method prepends `$.` if the path does not already start with `$`. Setting `value` to `null` writes JSON null to that field.

**`removeField(Map<String, Object> payload, String fieldPath)`** — calls `DocumentContext.delete(jsonPath)` to remove the field from the document entirely (as opposed to setting it null).

**JsonPath resolution rules:**

- `"email"` resolves to `$.email`
- `"address.city"` resolves to `$.address.city`
- `"$.address.city"` is used as-is
- `"items[0].sku"` resolves to `$.items[0].sku` (array index notation works)

**Examples:**

```java
// Set a top-level field
PayloadBuilder.updateField(payload, "email", "test@example.com");

// Set a nested field
PayloadBuilder.updateField(payload, "address.city", "London");

// Update a field inside an array element
PayloadBuilder.updateField(payload, "items[0].quantity", 5);

// Set a field to JSON null
PayloadBuilder.updateField(payload, "middleName", null);

// Remove a field entirely (field will be absent, not null)
PayloadBuilder.removeField(payload, "phoneNumber");
```

---

## 7. Utility Classes

### JsonUtils

**Purpose:** Jackson-backed serialisation and deserialisation. A single shared `ObjectMapper` with `INDENT_OUTPUT` is reused for performance.

**Public API:**

| Method | Description |
|---|---|
| `toMap(String json)` | Deserialises a JSON string to `Map<String, Object>` |
| `toMap(InputStream inputStream)` | Deserialises a stream to `Map<String, Object>` |
| `toJsonString(Object obj)` | Serialises any object to pretty-printed JSON |
| `fromJson(String json, Class<T> type)` | Deserialises to a specific type |
| `prettyPrint(String json)` | Re-formats a JSON string; returns original on parse error |
| `getMapper()` | Exposes the shared `ObjectMapper` for advanced use |

### FileUtils

**Purpose:** Classpath resource loading. Throws `IllegalArgumentException` (not `null`) when a resource is not found.

**Public API:**

| Method | Description |
|---|---|
| `getResourceAsStream(String path)` | Opens a classpath resource as `InputStream`; throws if missing |
| `readResourceAsString(String path)` | Reads a classpath resource as a UTF-8 string |
| `loadJsonAsMap(String path)` | Loads a JSON classpath resource into `Map<String, Object>` |

### TestDataReader

**Purpose:** Reads `src/test/resources/testdata/testdata.json` and provides typed access by dot-path. Resolves `${placeholder}` tokens using DataFaker at read time. The parsed map is cached in an `AtomicReference` after first load.

**Public API:**

| Method | Description |
|---|---|
| `get(String dotPath)` | Returns `Object`; resolves placeholders if the value is a String |
| `getString(String dotPath)` | Returns the value as `String` |
| `getMap(String dotPath)` | Returns the value as `Map<String, Object>`; throws if not a Map |
| `getList(String dotPath)` | Returns the value as `List<Object>`; throws if not a List |

**Supported placeholders:** `${randomEmail}`, `${randomUUID}`, `${timestamp}`, `${randomFirstName}`, `${randomLastName}`, `${randomPhone}`, `${randomName}`.

**Example:**

```java
String email = TestDataReader.getString("users.create.validUser.email");
// Returns a random email generated by DataFaker at call time
```

### HeaderManager

**Purpose:** Manages the `Map<String, String>` stored under `CTX_HEADERS` in `ScenarioContext`. All mutations go through this class; step defs never access the headers map directly.

**Public API:**

| Method | Description |
|---|---|
| `initDefaults(ScenarioContext ctx)` | Sets `Content-Type` and `Accept` to `application/json` if not already present |
| `set(ScenarioContext ctx, String name, String value)` | Sets or overwrites a header |
| `remove(ScenarioContext ctx, String name)` | Removes a header |
| `setAuthToken(ScenarioContext ctx, String token)` | Sets `Authorization: Bearer <token>` |
| `clearAuth(ScenarioContext ctx)` | Removes the `Authorization` header |
| `setBlocklistedHeader(ScenarioContext ctx, String name, String typeName)` | Resolves a `BlocklistedCharsProvider` by name and sets that value as a header |

### RetryUtils

**Purpose:** Wraps an action in a retry loop with configurable attempts and delay.

**Public API:**

```java
// Retry a Supplier up to 3 times with 1-second delay
Response r = RetryUtils.retry(3, 1000, () -> client.get("/status"));

// Retry a Runnable (no return value)
RetryUtils.retry(3, 500, () -> ResponseValidator.verifyStatusCode(response, 200));
```

Throws `RuntimeException("All N attempts failed", lastCause)` if all attempts fail.

### DateUtils

**Purpose:** UTC timestamp and date string generation for test data and assertions.

**Public API:**

| Method | Returns | Example |
|---|---|---|
| `nowIso()` | UTC ISO-8601 timestamp | `"2024-01-15T10:30:00Z"` |
| `todayDate()` | UTC date string | `"2024-01-15"` |
| `epochMs()` | `long` milliseconds | `1705312200000` |
| `futureDateIso(int daysFromNow)` | UTC ISO-8601 future date | `"2024-01-22T10:30:00Z"` |

### SchemaValidator

**Purpose:** Thin wrapper around RestAssured's `JsonSchemaValidator` for JSON Schema (draft-07) validation.

**Public API:**

```java
// schemaPath is relative to schemas/ on the classpath
SchemaValidator.validate(response, "users/user_response_schema.json");
```

The full classpath path becomes `schemas/users/user_response_schema.json`. Throws `AssertionError` on mismatch.

### ResponseValidator

**Purpose:** AssertJ-backed assertion helpers for HTTP responses. All methods throw `AssertionError` with a descriptive message on failure.

**Public API:**

| Method | What it checks |
|---|---|
| `verifyStatusCode(response, int)` | HTTP status code |
| `verifyResponseContainsField(response, jsonPath, value)` | Field exists and has expected string value |
| `verifyFieldExists(response, jsonPath)` | Field is non-null |
| `verifyFieldType(response, jsonPath, type)` | Type is one of: `string`, `int`, `boolean`, `array`, `object` |
| `verifyArraySize(response, jsonPath, int)` | Array has exact size |
| `verifyErrorMessage(response, code, message)` | Checks `error.code` and `error.message` fields |
| `verifyResponseTime(response, long)` | Response time is at or below the given milliseconds |
| `verifyHeaderInResponse(response, name, value)` | Response header has the expected value |
| `verifyResponseMatchesSchema(response, schemaPath)` | Delegates to `SchemaValidator.validate` |

### TokenManager

**Purpose:** Fetches and caches OAuth2 client-credentials bearer tokens per environment. Tokens are cached for one hour minus a 60-second buffer (effectively 59 minutes) in a `ConcurrentHashMap<String, CachedToken>` keyed by environment name.

**Public API:**

| Method | Description |
|---|---|
| `getToken()` | Returns a valid token; uses cache, manual override, or fetches fresh |
| `evictCache()` | Clears all cached tokens; call this if you need to force a re-fetch |

**Manual override:** Pass `-Dauth.token=<value>` to skip the token endpoint entirely. The value is used as-is (do not include the `"Bearer "` prefix; `HeaderManager.setAuthToken` adds it).

**Fetch mechanism:** Posts `grant_type=client_credentials` with `client_id` and `client_secret` from the active environment's properties file to the `auth.token.endpoint` path. Reads `access_token` from the JSON response.

### BlocklistedCharsProvider

See the dedicated section 9 below.

---

## 8. Step Definition Classes

### CommonSteps

Glue: scenario setup and test data context.

| Step pattern | Calls |
|---|---|
| `I am testing the {string} service` | `ctx.set(CTX_SERVICE, service)` |
| `the test data set is {string}` | `ctx.set("testDataSetPath", path)` |

To add a new setup step, add a `@Given` method to `CommonSteps` that writes the appropriate key into `ScenarioContext`.

### AuthSteps

Glue: authentication via credentials resolved from `testdata.json`.

| Step pattern | Calls |
|---|---|
| `I am authenticated as {string}` | `TestDataReader.getString(...)`, `HeaderManager.setAuthToken(ctx, token)` |
| `I am unauthenticated` | `HeaderManager.clearAuth(ctx)` |

### HeaderSteps

Glue: request header manipulation.

| Step pattern | Calls |
|---|---|
| `I set the header {string} to {string}` | `HeaderManager.set(ctx, name, value)` |
| `I remove the header {string}` | `HeaderManager.remove(ctx, name)` |
| `I send a blank value for the header {string}` | `HeaderManager.set(ctx, name, "")` |
| `I send a null value for the header {string}` | `HeaderManager.remove(ctx, name)` |
| `I send blocklisted chars of type {string} for the header {string}` | `HeaderManager.setBlocklistedHeader(ctx, name, type)` |
| `I set the auth token` | `TokenManager.getToken()`, `HeaderManager.setAuthToken(ctx, token)` |

### PayloadSteps

Glue: payload construction and mutation.

| Step pattern | Calls |
|---|---|
| `I load the payload from {string}` | `PayloadBuilder.loadPayload(service, file)`, `ctx.setPayload(payload)` |
| `I update the field {string} in the request body with {string}` | `PayloadBuilder.updateField(payload, path, value)` |
| `I update the field {string} in the request body with value from test data {string}` | `TestDataReader.get(path)`, `PayloadBuilder.updateField(...)` |
| `I remove the field {string} from the request body` | `PayloadBuilder.removeField(payload, path)` |
| `I send a blank value for the field {string} in the request body` | `PayloadBuilder.updateField(payload, path, "")` |
| `I send a null value for the field {string} in the request body` | `PayloadBuilder.updateField(payload, path, null)` |
| `I send blocklisted chars of type {string} for the field {string} in the request body` | `BlocklistedCharsProvider.fromName(type).getValue()`, `PayloadBuilder.updateField(...)` |

### RequestSteps

Glue: HTTP dispatch.

| Step pattern | Calls |
|---|---|
| `I send a {word} request to {string}` | `ApiClient.<method>(endpoint)` |
| `I send a {word} request to {string} with path param {string} as {string}` | Updates `ctx.getPathParams()`, then `ApiClient.<method>(endpoint)` |
| `I send a {word} request to {string} with query param {string} as {string}` | Updates `ctx.getQueryParams()`, then `ApiClient.<method>(endpoint)` |
| `I send a {word} request to {string} with the prepared payload` | `ApiClient.<method>(endpoint)` (payload already in context) |

### ResponseValidationSteps

Glue: assertions against `CTX_RESPONSE`. All steps retrieve the `Response` from context via `ctx.get(CTX_RESPONSE)` and delegate to `ResponseValidator`.

| Step pattern | Calls |
|---|---|
| `the response status code should be {int}` | `ResponseValidator.verifyStatusCode` |
| `the response should contain field {string} with value {string}` | `ResponseValidator.verifyResponseContainsField` |
| `the response should contain field {string}` | `ResponseValidator.verifyFieldExists` |
| `the response field {string} should be of type {string}` | `ResponseValidator.verifyFieldType` |
| `the response array {string} should have size {int}` | `ResponseValidator.verifyArraySize` |
| `the response should contain error code {string} and message {string}` | `ResponseValidator.verifyErrorMessage` |
| `the response time should be less than {int} ms` | `ResponseValidator.verifyResponseTime` |
| `the response header {string} should be {string}` | `ResponseValidator.verifyHeaderInResponse` |
| `the response should match schema {string}` | `ResponseValidator.verifyResponseMatchesSchema` |

### NegativeTestingSteps

Glue: security and auth failure scenarios.

| Step pattern | Calls |
|---|---|
| `I send the request without authentication` | `HeaderManager.clearAuth(ctx)` |
| `I send the request with an invalid token` | `HeaderManager.set(ctx, AUTHORIZATION_HEADER, INVALID_TOKEN_VALUE)` |
| `I send the request with an expired token` | `HeaderManager.set(ctx, AUTHORIZATION_HEADER, EXPIRED_TOKEN_VALUE)` |

---

## 9. BlocklistedCharsProvider

`BlocklistedCharsProvider` is an enum in `com.framework.utils`. Each constant represents a boundary-condition or adversarial string value used in negative tests. Step defs reference constants by their case-insensitive name from Gherkin.

**Full catalog:**

| Constant | Value | When to use |
|---|---|---|
| `EMPTY` | `""` | Verify the API rejects zero-length strings |
| `NULL` | Java `null` (becomes JSON null) | Verify the API handles a JSON null field |
| `BLANK_SPACES` | `"   "` (three spaces) | Verify the API rejects whitespace-only strings |
| `SQL_INJECTION` | `' OR '1'='1` | Verify the API sanitises SQL metacharacters |
| `XSS` | `<script>alert(1)</script>` | Verify the API sanitises HTML/JavaScript |
| `UNICODE_CONTROL` | A Unicode soft-hyphen character (U+00AD) | Verify the API handles invisible control characters |
| `EMOJI` | `🔥💀` | Verify the API handles multi-byte Unicode (emoji) |
| `VERY_LONG_STRING` | 10,000 `'A'` characters | Verify the API enforces length limits |
| `SPECIAL_CHARS` | `!@#$%^&*()_+{}[]|\:;"'<>,.?/~\`` | Verify the API sanitises shell and format metacharacters |
| `LEADING_TRAILING_SPACES` | `"  value  "` | Verify the API trims or rejects padded strings |

**Resolution at runtime:**

```java
// In a step def or directly:
String value = BlocklistedCharsProvider.fromName("SQL_INJECTION").getValue();
// value == "' OR '1'='1"
```

`fromName` is case-insensitive and trims whitespace, so `"sql_injection"`, `"SQL_INJECTION"`, and `" SQL_INJECTION "` all resolve to the same constant.

**Adding a new type:**

Add a new constant to the enum with a descriptive name and the string value. For `null`, pass the Java literal `null` — `getValue()` will return `null`, and `PayloadBuilder.updateField` will write JSON null. Document in this handbook which scenarios the new type is appropriate for.

```java
OVERSIZED_INTEGER(String.valueOf(Integer.MAX_VALUE + 1L)),
```

No other code changes are required; the new name becomes immediately usable in Gherkin.

---

## 10. Hooks

Hooks are in `com.framework.hooks.Hooks`. The class receives `ScenarioContext` via PicoContainer constructor injection.

**Execution order per scenario:**

```
1. @Before(order = 10)  beforeScenario     — always runs
2. @Before(order = 20)  beforeAuthScenario — runs only if scenario tagged @auth
3. [step 1]
4. @AfterStep           afterStep          — runs after step 1
5. [step 2]
6. @AfterStep           afterStep          — runs after step 2
   ... (repeats for each step)
N. @After(order = 10)   afterScenario      — always runs
```

A lower `order` value means earlier execution for `@Before`, and earlier execution for `@After` as well (both use the same ordering convention in this framework).

**`@Before(order = 10)` — `beforeScenario`:**
- Calls `ctx.clear()` — ensures no state from a previous scenario in the same thread leaks in.
- Calls `HeaderManager.initDefaults(ctx)` — writes `Content-Type` and `Accept` so steps that skip header setup still send valid JSON headers.
- Calls `RestAssured.reset()` — clears any globally set RestAssured configuration.
- Logs a separator banner with the scenario name, tags, and active environment.

**`@Before(value = "@auth", order = 20)` — `beforeAuthScenario`:**
- Calls `TokenManager.getToken()` which either returns a cached token or fetches a new one.
- Calls `HeaderManager.setAuthToken(ctx, token)` which writes `Authorization: Bearer <token>`.
- To apply this hook, tag the scenario or its feature with `@auth`.

**`@AfterStep` — `afterStep`:**
- Runs after every step regardless of pass/fail.
- On failure, attaches a short failure context note to the Cucumber scenario object. The full request/response is already attached by `RequestResponseLogger` — this attachment points the reader to that attachment.

**`@After(order = 10)` — `afterScenario`:**
- Calls `ctx.snapshot()` which returns an immutable copy of the current context map.
- Iterates the snapshot and replaces any key containing `"token"` or `"secret"` with `"***"`.
- Attaches the sanitised dump to the scenario and logs it.
- Calls `ctx.clear()` to release references.

---

## 11. Reporting Pipeline

Three report outputs are produced from a single test run:

**Extent Report (`target/extent-reports/index.html`)**

Driven by the `ExtentCucumberAdapter` plugin declared in `TestRunner`:

```java
"com.aventstack.extentreports.cucumber.adapter.ExtentCucumberAdapter:"
```

Configuration is read from `src/main/resources/extent.properties`. The report includes scenario pass/fail status, tags, step-level details, and any text attachments. Attachments are added via `scenario.attach(content, "text/plain", "label")` — called by both `RequestResponseLogger` (HTTP log) and `Hooks` (failure dump). `extent.reporter.spark.out=target/extent-reports/index.html` controls the output path.

**Cucumber HTML and JSON reports (`target/cucumber-reports/`)**

Also declared in `TestRunner`:

```java
"html:target/cucumber-reports/cucumber.html",
"json:target/cucumber-reports/cucumber.json"
```

The JSON file is the input for third-party dashboards (such as Jenkins Cucumber Trends or Allure via a converter).

**Maven Surefire (`target/surefire-reports/`)**

Surefire generates XML and HTML reports from TestNG's results. It is the source of truth for `[INFO] Tests run: N` in the Maven build output. Surefire reads `testng.xml` for parallelism configuration.

**How attachments reach the Extent report:**

Every call to `scenario.attach(...)` from within a Cucumber step, hook, or filter is captured by the Cucumber runtime and forwarded to all registered plugins including the Extent adapter. `RequestResponseLogger.filter` calls `scenario.attach(combined, "text/plain", "HTTP Request/Response")` once per request/response cycle.

---

## 12. Logging

Logging is configured in `src/main/resources/logback.xml`.

**Appenders:**

| Appender name | Output | Pattern | Retention |
|---|---|---|---|
| `CONSOLE` | Standard output | `HH:mm:ss.SSS [thread] LEVEL logger - message` | Session |
| `ROLLING_FILE` | `target/logs/api-tests.log` | Full timestamp + thread | 30 days |
| `HTTP_FILE` | `target/logs/http.log` | Short timestamp only | 7 days |

**Logger assignments:**

- The `REQUEST_RESPONSE` logger (used by `RequestResponseLogger`) writes at `DEBUG` to both `HTTP_FILE` and `CONSOLE`. It has `additivity="false"`, meaning these messages do not also appear in `ROLLING_FILE`.
- Root logger is `INFO`, writing to `CONSOLE` and `ROLLING_FILE`.
- Noisy third-party loggers (`io.netty`, `org.apache.http`, `io.restassured`, `org.reflections`) are set to `WARN`.

**Enabling DEBUG for one package:**

Add a `<logger>` element to `logback.xml`:

```xml
<logger name="com.framework.utils" level="DEBUG"/>
```

This enables `DEBUG`-level output from all classes in `com.framework.utils` without affecting other packages. Remove or change back to `INFO` when done.

**Suppressing HTTP body logging:**

Set `log.request.response=false` in the environment's properties file or pass `-Dlog.request.response=false`. The `RequestResponseLogger` will still run (it attaches to the Extent report) but it will not call `log.debug` on the combined log string.

---

## 13. Parallel Execution

Parallel execution is enabled through two mechanisms that must both be configured:

**TestRunner DataProvider:**

```java
@Override
@DataProvider(parallel = true)
public Object[][] scenarios() {
    return super.scenarios();
}
```

This makes Cucumber's scenario DataProvider parallel, allowing TestNG to run scenarios in parallel threads.

**testng.xml thread configuration:**

```xml
<suite name="API Automation Suite" parallel="tests" thread-count="4">
```

**Maven Surefire configuration (in `pom.xml`):**

```xml
<property><name>parallel</name><value>methods</value></property>
<property><name>thread-count</name><value>4</value></property>
```

**Concurrency caveats:**

- **Token cache:** `TokenManager.TOKEN_CACHE` is a `ConcurrentHashMap` shared across all threads. Multiple threads may attempt a token fetch simultaneously on first access; the `ConcurrentHashMap` ensures both will succeed and the last write wins — this is safe because the tokens are functionally equivalent (same credentials, same env). Use `evictCache()` only from a single thread (for example, a `@BeforeSuite` hook) to avoid races.
- **ScenarioContext is not shared:** Each scenario gets its own `ScenarioContext` instance from PicoContainer. There is no shared mutable state between scenarios.
- **RestAssured.reset():** `Hooks.beforeScenario` calls `RestAssured.reset()` which modifies RestAssured's static global state. This is safe here because `RestAssured.given()` in `RequestSpecBuilder.build` creates a new `RequestSpecification` and does not rely on global config being preserved across calls.
- **Logback:** Logback is thread-safe. All appenders handle concurrent writes correctly.

---

## 14. CI Integration

### GitHub Actions

```yaml
name: API Tests
on:
  push:
    branches: [main, develop]
  pull_request:

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Run API tests
        run: mvn test -Denv=qa -Dcucumber.filter.tags="@smoke or @regression"
      - name: Upload Extent Report
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: extent-report
          path: target/extent-reports/
```

### Jenkins

```groovy
stage('API Tests') {
    steps {
        sh 'mvn test -Denv=qa -Dcucumber.filter.tags="@smoke or @regression"'
    }
    post {
        always {
            publishHTML(target: [
                allowMissing: false,
                reportDir: 'target/extent-reports',
                reportFiles: 'index.html',
                reportName: 'Extent Report'
            ])
            junit 'target/surefire-reports/*.xml'
        }
    }
}
```

The `junit` step reads Surefire XML for pass/fail counts. `publishHTML` serves the Extent report from the Jenkins build page. Both `post { always { ... } }` blocks run even when tests fail so that reports are always available.

---

## 15. Extending the Framework

### Adding a new service

1. Create `src/test/resources/payloads/<service>/` and add payload JSON files.
2. Optionally add `src/test/resources/schemas/<service>/` for JSON Schema files.
3. Add a block to `testdata.json` under the service name.
4. Create `src/test/resources/features/<service>/` and add feature files.
5. No Java change is needed if the service uses only existing HTTP methods and step patterns.

### Adding a new environment

1. Create `src/main/resources/config/app.<env>.properties` with at minimum `base.uri=<url>`.
2. Run with `-Denv=<env>`. No Java change is needed.

### Adding a new auth flow

If the service uses a non-standard auth mechanism (for example, API key instead of Bearer token):

1. Add the API key value to the environment properties file.
2. Add a `getApiKey()` method to `ConfigManager` using `getRequiredProperty`.
3. Add a new step definition in `AuthSteps` or `HeaderSteps`, for example:

```java
@Given("I set the API key header")
public void iSetApiKeyHeader() {
    String key = ConfigManager.INSTANCE.getRequiredProperty("api.key");
    HeaderManager.set(ctx, "X-Api-Key", key);
}
```

### Adding a new validation step

Add a `@Then` method to `ResponseValidationSteps` that calls one or more `ResponseValidator` methods or a new method you add to `ResponseValidator`. Keep `ResponseValidator` methods reusable (they should not depend on `ScenarioContext`) so they can be called from multiple step defs.

```java
@Then("the response body should not be empty")
public void theResponseBodyShouldNotBeEmpty() {
    String body = getResponse().getBody().asString();
    Assertions.assertThat(body).as("Response body").isNotBlank();
}
```

### Adding a new blocklisted char type

Add a new constant to `BlocklistedCharsProvider`:

```java
NULL_BYTES("  "),
```

The constant is immediately available in Gherkin as `"NULL_BYTES"`. Document its purpose in section 9 of this handbook.

### Adding a new reporter

Declare the reporter plugin class in the `plugin` array of `@CucumberOptions` in `TestRunner`. If the reporter requires configuration, add a corresponding properties file to `src/main/resources/`. The Cucumber runtime will invoke the plugin for every scenario event.

---

## 16. Conventions

### File naming

| Artifact | Convention | Example |
|---|---|---|
| Feature files | `<resource>_<verb>.feature` | `orders_create.feature` |
| Payload files | `<verb>_<resource>.json` | `create_order.json` |
| Schema files | `<resource>_response_schema.json` | `order_response_schema.json` |
| Step def classes | `<Domain>Steps.java` | `OrderSteps.java` |
| Properties files | `app.<env>.properties` | `app.uat.properties` |

### Tag naming

| Tag | When to apply |
|---|---|
| `@smoke` | Scenarios that should pass before any deployment; fast, critical-path tests |
| `@regression` | Full regression suite; all non-smoke scenarios that verify existing behaviour |
| `@positive` | Scenario verifies the happy path with valid input |
| `@negative` | Scenario verifies error handling, validation, or security rejection |
| `@auth` | The `@Before(value = "@auth")` hook should auto-inject a token; apply when the endpoint requires authentication and you want the hook to handle it rather than an explicit step |
| `@<service>` | One tag per API resource (for example, `@users`, `@orders`); allows filtering by service |

Every scenario must carry: one scope tag (`@smoke` or `@regression`), one polarity tag (`@positive` or `@negative`), and one service tag. `@auth` is applied only when auto-token injection is required.

### Step phrasing

- `Given` steps set up preconditions: loading payloads, setting headers, authenticating.
- `When` steps perform the action: sending the HTTP request.
- `Then` steps assert outcomes: response code, fields, schema, timing.
- Do not mix `When` and `Then` in the same step method.
- Step text uses present tense and reads as a specification statement, not an instruction: `the response status code should be 201`, not `check that the status code is 201`.
- Path parameters in step text use curly braces for Cucumber expressions: `{string}`, `{int}`, `{word}`. Do not embed literal values in the step pattern; pass them as parameters.
