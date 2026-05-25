package com.framework.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Classpath resource loading utilities.
 */
public final class FileUtils {

    private static final Logger log = LoggerFactory.getLogger(FileUtils.class);

    private FileUtils() {}

    /**
     * Opens a classpath resource as an InputStream.
     *
     * @throws IllegalArgumentException if the resource cannot be found
     */
    public static InputStream getResourceAsStream(String path) {
        InputStream stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(path);
        if (stream == null) {
            throw new IllegalArgumentException("Classpath resource not found: " + path);
        }
        return stream;
    }

    /**
     * Reads a classpath resource and returns its contents as a UTF-8 string.
     */
    public static String readResourceAsString(String path) {
        try (InputStream in = getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read classpath resource: " + path, e);
        }
    }

    /**
     * Loads a JSON classpath resource into a mutable {@code Map<String, Object>}.
     */
    public static Map<String, Object> loadJsonAsMap(String path) {
        log.debug("Loading JSON resource: {}", path);
        try (InputStream in = getResourceAsStream(path)) {
            return JsonUtils.toMap(in);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load JSON resource: " + path, e);
        }
    }
}
