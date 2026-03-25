package com.flexiwms.platform.infrastructure.utils;

public final class EnvironmentUtils {

    private EnvironmentUtils() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T getSystemPropertyWithFallback(
            final Class<T> type,
            final String key,
            final T fallback) {

        final String v = System.getProperty(key);
        if (v == null || v.isEmpty()) {
            return fallback;
        }
        if (type == String.class) {
            return (T) v;
        }
        if (type == Integer.class) {
            return (T) Integer.valueOf(v.trim());
        }
        throw new IllegalArgumentException("Unsupported type: " + type);
    }
}
