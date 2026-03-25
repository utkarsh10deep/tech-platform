package com.flexiwms.platform.infrastructure.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EnvironmentUtilsTest {

    @Test
    void getSystemPropertyWithFallback_missingKey_returnsFallback() {
        assertEquals("fb", EnvironmentUtils.getSystemPropertyWithFallback(String.class, "non.existent.key." + System.nanoTime(), "fb"));
    }

    @Test
    void getSystemPropertyWithFallback_stringType_returnsValue() {
        String key = "test.prop." + System.nanoTime();
        System.setProperty(key, "  hello  ");
        try {
            assertEquals("  hello  ", EnvironmentUtils.getSystemPropertyWithFallback(String.class, key, "fallback"));
        } finally {
            System.clearProperty(key);
        }
    }

    @Test
    void getSystemPropertyWithFallback_integerType_parses() {
        String key = "test.int." + System.nanoTime();
        System.setProperty(key, " 42 ");
        try {
            assertEquals(42, EnvironmentUtils.getSystemPropertyWithFallback(Integer.class, key, 0));
        } finally {
            System.clearProperty(key);
        }
    }

    @Test
    void getSystemPropertyWithFallback_integerType_invalidNumber_throws() {
        String key = "test.badint." + System.nanoTime();
        System.setProperty(key, "not-a-number");
        try {
            assertThrows(NumberFormatException.class, () ->
                    EnvironmentUtils.getSystemPropertyWithFallback(Integer.class, key, 0));
        } finally {
            System.clearProperty(key);
        }
    }

    @Test
    void getSystemPropertyWithFallback_unsupportedType_throws() {
        String key = "unsupported.long.type." + System.nanoTime();
        System.setProperty(key, "1");
        try {
            assertThrows(IllegalArgumentException.class, () ->
                    EnvironmentUtils.getSystemPropertyWithFallback(Long.class, key, 0L));
        } finally {
            System.clearProperty(key);
        }
    }
}
