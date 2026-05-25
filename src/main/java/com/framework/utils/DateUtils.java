package com.framework.utils;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Date and timestamp helpers used in test data generation and assertions.
 */
public final class DateUtils {

    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private DateUtils() {}

    /** Returns the current UTC timestamp in ISO-8601 format (e.g. 2024-01-15T10:30:00Z). */
    public static String nowIso() {
        return LocalDateTime.now(ZoneOffset.UTC).format(ISO_FORMATTER);
    }

    /** Returns the current UTC date as a string (e.g. 2024-01-15). */
    public static String todayDate() {
        return LocalDateTime.now(ZoneOffset.UTC).format(DATE_FORMATTER);
    }

    /** Returns the current epoch time in milliseconds. */
    public static long epochMs() {
        return System.currentTimeMillis();
    }

    /** Returns a UTC timestamp offset by the given number of days. */
    public static String futureDateIso(int daysFromNow) {
        return LocalDateTime.now(ZoneOffset.UTC).plusDays(daysFromNow).format(ISO_FORMATTER);
    }
}
