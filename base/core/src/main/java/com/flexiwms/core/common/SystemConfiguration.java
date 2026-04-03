package com.flexiwms.core.common;

import java.util.stream.Stream;

public class SystemConfiguration {

    public static final String KEY_VALUE_SEPARATOR = "=";

    private SystemConfiguration() {
        throw new IllegalStateException("Utility class");
    }

    public static class Property {
        private final String key;
        private final String value;

        Property(final String key, final String value) {
            this.key = key;
            this.value = value;
        }

        public String getKey() {
            return key;
        }

        public String getValue() {
            return value;
        }
    }

    public static class Properties {

        private Properties() {
            throw new IllegalStateException("Utility class");
        }

        public static void apply(Stream<String> systemProperties) {
            systemProperties
                    .map(s -> {
                        final var kv = s.split(KEY_VALUE_SEPARATOR);
                        return new SystemConfiguration.Property(kv[0], kv[1]);
                    })
                    .forEach(prop -> System.setProperty(prop.getKey(), prop.getValue()));
        }
    }
}
