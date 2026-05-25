package com.framework.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

/**
 * JSON serialisation / deserialisation helpers backed by Jackson.
 * A single shared {@link ObjectMapper} is reused for performance.
 */
public final class JsonUtils {

    private static final Logger log = LoggerFactory.getLogger(JsonUtils.class);
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private JsonUtils() {}

    /**
     * Deserialises a JSON string into a mutable {@code Map<String, Object>}.
     */
    public static Map<String, Object> toMap(String json) {
        try {
            return MAPPER.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (IOException e) {
            throw new RuntimeException("Failed to parse JSON string into Map", e);
        }
    }

    /**
     * Deserialises a classpath resource (InputStream) into a mutable {@code Map<String, Object>}.
     */
    public static Map<String, Object> toMap(InputStream inputStream) {
        try {
            return MAPPER.readValue(inputStream, new TypeReference<Map<String, Object>>() {});
        } catch (IOException e) {
            throw new RuntimeException("Failed to parse JSON InputStream into Map", e);
        }
    }

    /**
     * Serialises any object to a pretty-printed JSON string.
     */
    public static String toJsonString(Object obj) {
        try {
            return MAPPER.writeValueAsString(obj);
        } catch (IOException e) {
            throw new RuntimeException("Failed to serialise object to JSON", e);
        }
    }

    /**
     * Deserialises a JSON string to the specified target type.
     */
    public static <T> T fromJson(String json, Class<T> type) {
        try {
            return MAPPER.readValue(json, type);
        } catch (IOException e) {
            throw new RuntimeException("Failed to deserialise JSON to " + type.getSimpleName(), e);
        }
    }

    /**
     * Returns a pretty-printed version of a JSON string. Falls back to the original string on error.
     */
    public static String prettyPrint(String json) {
        try {
            Object parsed = MAPPER.readValue(json, Object.class);
            return MAPPER.writeValueAsString(parsed);
        } catch (Exception e) {
            log.debug("Could not pretty-print JSON: {}", e.getMessage());
            return json;
        }
    }

    /** Exposes the shared ObjectMapper for advanced use. */
    public static ObjectMapper getMapper() {
        return MAPPER;
    }
}
