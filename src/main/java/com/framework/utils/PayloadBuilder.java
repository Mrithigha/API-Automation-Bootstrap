package com.framework.utils;

import com.framework.constants.FrameworkConstants;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Utility for loading and mutating JSON request payloads.
 * Uses Jayway JsonPath for nested field navigation and mutation.
 */
public final class PayloadBuilder {

    private static final Logger log = LoggerFactory.getLogger(PayloadBuilder.class);

    private static final Configuration JSONPATH_CONFIG = Configuration.defaultConfiguration()
            .addOptions(Option.DEFAULT_PATH_LEAF_TO_NULL);

    private PayloadBuilder() {}

    /**
     * Loads a payload JSON file from the classpath as a mutable map.
     *
     * @param service  service/resource folder name (e.g. "users")
     * @param endpoint file name without extension (e.g. "create_user")
     */
    public static Map<String, Object> loadPayload(String service, String endpoint) {
        String path = FrameworkConstants.PAYLOADS_BASE_PATH + service + "/" + endpoint + ".json";
        log.debug("Loading payload: {}", path);
        return FileUtils.loadJsonAsMap(path);
    }

    /**
     * Updates a field in the payload map using dot-notation or JsonPath ($.a.b or a.b).
     * Supports array notation: {@code items[0].sku}.
     *
     * @param payload   the mutable payload map
     * @param fieldPath dot-notation or JsonPath expression
     * @param value     the new value (null sets the field to JSON null)
     */
    public static void updateField(Map<String, Object> payload, String fieldPath, Object value) {
        String jsonPath = normaliseJsonPath(fieldPath);
        log.debug("Updating field '{}' to '{}'", jsonPath, value);
        String json = JsonUtils.toJsonString(payload);
        DocumentContext ctx = JsonPath.using(JSONPATH_CONFIG).parse(json);
        ctx.set(jsonPath, value);
        Map<String, Object> updated = JsonUtils.toMap(ctx.jsonString());
        payload.clear();
        payload.putAll(updated);
    }

    /**
     * Removes a field from the payload map.
     *
     * @param payload   the mutable payload map
     * @param fieldPath dot-notation or JsonPath expression
     */
    public static void removeField(Map<String, Object> payload, String fieldPath) {
        String jsonPath = normaliseJsonPath(fieldPath);
        log.debug("Removing field '{}'", jsonPath);
        String json = JsonUtils.toJsonString(payload);
        DocumentContext ctx = JsonPath.using(JSONPATH_CONFIG).parse(json);
        ctx.delete(jsonPath);
        Map<String, Object> updated = JsonUtils.toMap(ctx.jsonString());
        payload.clear();
        payload.putAll(updated);
    }

    /**
     * Serialises the payload map to a JSON string.
     */
    public static String toJsonString(Map<String, Object> payload) {
        return JsonUtils.toJsonString(payload);
    }

    /**
     * Ensures the path starts with "$." for Jayway JsonPath.
     * Converts "a.b.c" → "$.a.b.c" and leaves "$.a.b.c" unchanged.
     */
    private static String normaliseJsonPath(String fieldPath) {
        if (fieldPath.startsWith("$")) {
            return fieldPath;
        }
        return "$." + fieldPath;
    }
}
