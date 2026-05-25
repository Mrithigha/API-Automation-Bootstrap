package com.framework.utils;

import com.framework.constants.FrameworkConstants;
import com.framework.context.ScenarioContext;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages HTTP request headers stored in {@link ScenarioContext}.
 * Initialises defaults and provides typed mutation helpers.
 */
public final class HeaderManager {

    private HeaderManager() {}

    /**
     * Initialises the context headers map with framework defaults if not already present.
     */
    public static void initDefaults(ScenarioContext ctx) {
        if (!ctx.contains(FrameworkConstants.CTX_HEADERS)) {
            Map<String, String> headers = new HashMap<>();
            headers.put(FrameworkConstants.CONTENT_TYPE_HEADER, FrameworkConstants.CONTENT_TYPE_JSON);
            headers.put(FrameworkConstants.ACCEPT_HEADER, FrameworkConstants.ACCEPT_JSON);
            ctx.setHeaders(headers);
        }
    }

    /**
     * Sets or overwrites a single header in the context.
     */
    public static void set(ScenarioContext ctx, String name, String value) {
        ensureHeaders(ctx).put(name, value);
    }

    /**
     * Removes a header from the context.
     */
    public static void remove(ScenarioContext ctx, String name) {
        ensureHeaders(ctx).remove(name);
    }

    /**
     * Sets the Authorization header to "Bearer {token}".
     */
    public static void setAuthToken(ScenarioContext ctx, String token) {
        ensureHeaders(ctx).put(FrameworkConstants.AUTHORIZATION_HEADER, "Bearer " + token);
    }

    /**
     * Removes the Authorization header entirely (unauthenticated request).
     */
    public static void clearAuth(ScenarioContext ctx) {
        ensureHeaders(ctx).remove(FrameworkConstants.AUTHORIZATION_HEADER);
    }

    /**
     * Sets a header to a blocklisted character value by type name.
     *
     * @param typeName case-insensitive {@link BlocklistedCharsProvider} constant name
     */
    public static void setBlocklistedHeader(ScenarioContext ctx, String name, String typeName) {
        String value = BlocklistedCharsProvider.fromName(typeName).getValue();
        set(ctx, name, value);
    }

    private static Map<String, String> ensureHeaders(ScenarioContext ctx) {
        if (!ctx.contains(FrameworkConstants.CTX_HEADERS)) {
            ctx.setHeaders(new HashMap<>());
        }
        return ctx.getHeaders();
    }
}
