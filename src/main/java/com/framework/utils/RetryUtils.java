package com.framework.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * Simple retry utility for flaky or eventually-consistent API calls.
 */
public final class RetryUtils {

    private static final Logger log = LoggerFactory.getLogger(RetryUtils.class);

    private RetryUtils() {}

    /**
     * Executes the supplier up to {@code maxAttempts} times, returning the first successful result.
     * Re-throws the last exception if all attempts fail.
     *
     * @param maxAttempts   maximum number of attempts
     * @param delayMs       delay between attempts in milliseconds
     * @param supplier      the action to retry
     */
    public static <T> T retry(int maxAttempts, long delayMs, Supplier<T> supplier) {
        Throwable lastException = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return supplier.get();
            } catch (Exception e) {
                lastException = e;
                log.warn("Attempt {}/{} failed: {}", attempt, maxAttempts, e.getMessage());
                if (attempt < maxAttempts) {
                    sleep(delayMs);
                }
            }
        }
        throw new RuntimeException("All " + maxAttempts + " attempts failed", lastException);
    }

    /**
     * Executes the runnable up to {@code maxAttempts} times.
     */
    public static void retry(int maxAttempts, long delayMs, Runnable runnable) {
        retry(maxAttempts, delayMs, () -> { runnable.run(); return null; });
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
