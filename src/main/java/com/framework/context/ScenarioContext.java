package com.framework.context;

import com.framework.constants.FrameworkConstants;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-scenario shared state injected into all step definition classes via PicoContainer.
 * A new instance is created for each Cucumber scenario, so no cross-scenario pollution.
 * All mutations go through typed convenience methods to keep step defs readable.
 */
public class ScenarioContext {

    private final Map<String, Object> store = new ConcurrentHashMap<>();

    /** Stores a value under the given key. */
    public void set(String key, Object value) {
        if (value == null) {
            store.remove(key);
        } else {
            store.put(key, value);
        }
    }

    /** Retrieves a value by key, returning null if absent. */
    public Object get(String key) {
        return store.get(key);
    }

    /** Retrieves a value as String. */
    public String getString(String key) {
        Object v = store.get(key);
        return v == null ? null : v.toString();
    }

    /** Retrieves a value as Integer. */
    public Integer getInt(String key) {
        Object v = store.get(key);
        if (v == null) return null;
        if (v instanceof Integer i) return i;
        return Integer.parseInt(v.toString());
    }

    /** Returns true if the key is present. */
    public boolean contains(String key) {
        return store.containsKey(key);
    }

    /** Removes a key from the context. */
    public void remove(String key) {
        store.remove(key);
    }

    /** Clears the entire context. */
    public void clear() {
        store.clear();
    }

    // ===== Typed convenience accessors for well-known keys =====

    @SuppressWarnings("unchecked")
    public Map<String, Object> getPayload() {
        return (Map<String, Object>) get(FrameworkConstants.CTX_PAYLOAD);
    }

    public void setPayload(Map<String, Object> payload) {
        set(FrameworkConstants.CTX_PAYLOAD, payload);
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> getHeaders() {
        return (Map<String, String>) get(FrameworkConstants.CTX_HEADERS);
    }

    public void setHeaders(Map<String, String> headers) {
        set(FrameworkConstants.CTX_HEADERS, headers);
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> getPathParams() {
        return (Map<String, String>) get(FrameworkConstants.CTX_PATH_PARAMS);
    }

    public void setPathParams(Map<String, String> pathParams) {
        set(FrameworkConstants.CTX_PATH_PARAMS, pathParams);
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> getQueryParams() {
        return (Map<String, String>) get(FrameworkConstants.CTX_QUERY_PARAMS);
    }

    public void setQueryParams(Map<String, String> queryParams) {
        set(FrameworkConstants.CTX_QUERY_PARAMS, queryParams);
    }

    public String getAuthToken() {
        return getString(FrameworkConstants.CTX_AUTH_TOKEN);
    }

    public void setAuthToken(String token) {
        set(FrameworkConstants.CTX_AUTH_TOKEN, token);
    }

    /** Stores the current Cucumber Scenario for use by clients and loggers. */
    public void setScenario(io.cucumber.java.Scenario scenario) {
        set("__scenario__", scenario);
    }

    /** Returns the current Cucumber Scenario, or null if not yet set. */
    public io.cucumber.java.Scenario getScenario() {
        return (io.cucumber.java.Scenario) get("__scenario__");
    }

    /** Returns a snapshot of the full context map for diagnostic logging. */
    public Map<String, Object> snapshot() {
        return Map.copyOf(store);
    }
}
