package com.flexiwms.platform.infrastructure.utils;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public abstract class DateTimeUtil {

    private static final ZoneOffset UTC = ZoneOffset.UTC;
    private static final DateTimeFormatter ISO_OFFSET = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private DateTimeUtil() {
    }

    public static ZonedDateTime getUtcNow() {
        return ZonedDateTime.now(UTC);
    }

    public static ZonedDateTime getDefault() {
        return getUtcNow();
    }

    public static ZonedDateTime fromString(final String s) {
        if (s == null || s.isBlank()) {
            return getDefault();
        }
        try {
            return ZonedDateTime.parse(s);
        } catch (DateTimeParseException e) {
            try {
                return ZonedDateTime.parse(s, ISO_OFFSET);
            } catch (DateTimeParseException e2) {
                return getDefault();
            }
        }
    }

    public static String toString(final ZonedDateTime zdt) {
        if (zdt == null) {
            return "";
        }
        return zdt.format(ISO_OFFSET);
    }

    public static String to8601String(final ZonedDateTime zdt) {
        return toString(zdt);
    }

    public static String nanoTimeToStr(final long nanos) {
        if (nanos < 1_000L) {
            return nanos + " ns";
        }
        if (nanos < 1_000_000L) {
            return String.format("%.3f µs", nanos / 1_000.0);
        }
        if (nanos < 1_000_000_000L) {
            return String.format("%.3f ms", nanos / 1_000_000.0);
        }
        return String.format("%.3f s", nanos / 1_000_000_000.0);
    }
}
