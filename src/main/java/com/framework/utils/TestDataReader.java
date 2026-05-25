package com.framework.utils;

import com.framework.constants.FrameworkConstants;
import net.datafaker.Faker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Reads test data from the single canonical {@code testdata.json} file.
 * Resolves {@code ${placeholder}} tokens via DataFaker at read time.
 */
public final class TestDataReader {

    private static final Logger log = LoggerFactory.getLogger(TestDataReader.class);
    private static final Faker FAKER = new Faker();
    private static final AtomicReference<Map<String, Object>> CACHE = new AtomicReference<>();

    private TestDataReader() {}

    /**
     * Loads the entire testdata.json, cached after first read.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> loadData() {
        Map<String, Object> existing = CACHE.get();
        if (existing != null) {
            return existing;
        }
        Map<String, Object> loaded = FileUtils.loadJsonAsMap(FrameworkConstants.TESTDATA_FILE);
        CACHE.compareAndSet(null, loaded);
        return CACHE.get();
    }

    /**
     * Retrieves a value by dot-separated path (e.g. {@code users.credentials.standardUser.email}).
     * Performs placeholder resolution on string values.
     */
    public static Object get(String dotPath) {
        Object value = traverse(dotPath);
        if (value instanceof String s) {
            return resolvePlaceholders(s);
        }
        return value;
    }

    /**
     * Retrieves a value as String.
     */
    public static String getString(String dotPath) {
        Object v = get(dotPath);
        return v == null ? null : v.toString();
    }

    /**
     * Retrieves a value as a Map.
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> getMap(String dotPath) {
        Object v = traverse(dotPath);
        if (v instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        throw new RuntimeException("Test data at '" + dotPath + "' is not a Map: " + v);
    }

    /**
     * Retrieves a value as a List.
     */
    @SuppressWarnings("unchecked")
    public static List<Object> getList(String dotPath) {
        Object v = traverse(dotPath);
        if (v instanceof List<?> list) {
            return (List<Object>) list;
        }
        throw new RuntimeException("Test data at '" + dotPath + "' is not a List: " + v);
    }

    /** Navigates the nested map using the dot-delimited path. */
    @SuppressWarnings("unchecked")
    private static Object traverse(String dotPath) {
        String[] keys = dotPath.split("\\.");
        Object current = loadData();
        for (String key : keys) {
            if (!(current instanceof Map<?, ?> map)) {
                throw new RuntimeException("Test data path '" + dotPath + "' is not traversable at '" + key + "'");
            }
            current = ((Map<String, Object>) map).get(key);
            if (current == null) {
                log.warn("Test data key '{}' not found in path '{}'", key, dotPath);
                return null;
            }
        }
        return current;
    }

    /**
     * Resolves ${placeholder} tokens using DataFaker.
     * Supported placeholders: randomEmail, randomUUID, timestamp, randomFirstName,
     * randomLastName, randomPhone, randomName.
     */
    static String resolvePlaceholders(String value) {
        if (!value.contains(FrameworkConstants.PLACEHOLDER_PREFIX)) {
            return value;
        }
        String result = value;
        result = result.replace("${randomEmail}", FAKER.internet().emailAddress());
        result = result.replace("${randomUUID}", UUID.randomUUID().toString());
        result = result.replace("${timestamp}", String.valueOf(System.currentTimeMillis()));
        result = result.replace("${randomFirstName}", FAKER.name().firstName());
        result = result.replace("${randomLastName}", FAKER.name().lastName());
        result = result.replace("${randomPhone}", FAKER.phoneNumber().phoneNumber());
        result = result.replace("${randomName}", FAKER.name().fullName());
        if (result.contains(FrameworkConstants.PLACEHOLDER_PREFIX)) {
            log.warn("Unresolved placeholder(s) in test data value: {}", result);
        }
        return result;
    }
}
