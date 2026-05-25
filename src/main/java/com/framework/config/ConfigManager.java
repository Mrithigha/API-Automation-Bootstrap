package com.framework.config;

import com.framework.constants.FrameworkConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Singleton configuration manager.
 * Load order: application.master → app.{env}.properties → system property overrides.
 * Thread-safe via static inner holder (initialisation-on-demand idiom).
 */
public final class ConfigManager {

    private static final Logger log = LoggerFactory.getLogger(ConfigManager.class);

    /** Lazy, thread-safe singleton via static inner holder. */
    public static final ConfigManager INSTANCE = Holder.INSTANCE;

    private static final class Holder {
        static final ConfigManager INSTANCE = new ConfigManager();
    }

    private final Properties props = new Properties();
    private String activeEnv;

    private ConfigManager() {
        loadConfiguration();
    }

    private void loadConfiguration() {
        String envFromSysProp = System.getProperty(FrameworkConstants.SYSPROP_ENV);
        if (envFromSysProp != null && !envFromSysProp.isBlank()) {
            activeEnv = envFromSysProp.trim();
        } else {
            activeEnv = readMasterEnv();
        }
        log.info("Active environment: {}", activeEnv);
        loadEnvProperties(activeEnv);
    }

    private String readMasterEnv() {
        Properties master = new Properties();
        try (InputStream in = getResourceStream(FrameworkConstants.MASTER_CONFIG_FILE)) {
            if (in == null) {
                log.warn("application.master not found; defaulting to '{}'", FrameworkConstants.DEFAULT_ENV);
                return FrameworkConstants.DEFAULT_ENV;
            }
            master.load(in);
            return master.getProperty(FrameworkConstants.SYSPROP_ENV, FrameworkConstants.DEFAULT_ENV).trim();
        } catch (IOException e) {
            log.warn("Failed to read application.master; defaulting to '{}'", FrameworkConstants.DEFAULT_ENV, e);
            return FrameworkConstants.DEFAULT_ENV;
        }
    }

    private void loadEnvProperties(String env) {
        String fileName = FrameworkConstants.APP_PROPERTIES_PREFIX + env + FrameworkConstants.APP_PROPERTIES_SUFFIX;
        try (InputStream in = getResourceStream(fileName)) {
            if (in == null) {
                throw new IllegalStateException("Environment config not found: " + fileName);
            }
            props.load(in);
            log.debug("Loaded properties from {}", fileName);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load environment config: " + fileName, e);
        }
    }

    private InputStream getResourceStream(String path) {
        return Thread.currentThread().getContextClassLoader().getResourceAsStream(path);
    }

    /** Returns the active environment name (e.g. "qa", "stage"). */
    public String getActiveEnv() {
        return activeEnv;
    }

    /** Returns the base URI from config (e.g. https://api.qa.example.com). */
    public String getBaseUri() {
        return getRequiredProperty(FrameworkConstants.PROP_BASE_URI);
    }

    /** Returns the base path from config (e.g. /v1). */
    public String getBasePath() {
        return getPropertyOrDefault(FrameworkConstants.PROP_BASE_PATH, "");
    }

    /** Returns the default HTTP timeout in milliseconds. */
    public long getTimeoutMs() {
        return Long.parseLong(getPropertyOrDefault(FrameworkConstants.PROP_TIMEOUT_MS,
                String.valueOf(FrameworkConstants.DEFAULT_TIMEOUT_MS)));
    }

    /**
     * Returns the value for the given property key.
     *
     * @throws IllegalStateException if the key is not present
     */
    public String getRequiredProperty(String key) {
        String value = props.getProperty(key);
        if (value == null) {
            throw new IllegalStateException("Required config property not found: " + key);
        }
        return value;
    }

    /** Returns the value for the given property key, or null if absent. */
    public String getProperty(String key) {
        return props.getProperty(key);
    }

    /** Returns the value for the given property key, or {@code defaultValue} if absent. */
    public String getPropertyOrDefault(String key, String defaultValue) {
        return props.getProperty(key, defaultValue);
    }

    /** Whether request/response logging is enabled. */
    public boolean isRequestResponseLoggingEnabled() {
        String sysProp = System.getProperty(FrameworkConstants.SYSPROP_LOG_REQUEST_RESPONSE);
        if (sysProp != null) {
            return Boolean.parseBoolean(sysProp);
        }
        return Boolean.parseBoolean(getPropertyOrDefault(FrameworkConstants.PROP_LOG_REQUEST_RESPONSE, "true"));
    }
}
