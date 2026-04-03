package com.flexiwms.platform.infrastructure.utils;

import com.typesafe.config.Config;
import com.typesafe.config.ConfigValue;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class ConfigUtil {

    private ConfigUtil() {
    }

    public static Optional<ConfigKeyValue> getScopedConfigKeyValue(final Config config, final String keyName) {
        return getAllAsStream(config, keyName)
                .max(Comparator.comparingInt(entry -> entry.getKey().length()))
                .map(entry -> new ConfigKeyValue(entry.getKey(), keyName, String.valueOf(entry.getValue().unwrapped())));
    }

    public static Stream<Map.Entry<String, ConfigValue>> getAllAsStream(final Config config, final String keyName) {
        if (config == null || keyName == null || keyName.isEmpty()) {
            return Stream.empty();
        }
        return config.entrySet().stream()
                .filter(entry -> entry.getKey().endsWith(keyName));
    }

    public static final class ConfigKeyValue {
        private final String keyPath;
        private final String keyName;
        private final String value;

        public ConfigKeyValue(final String keyPath, final String keyName, final String value) {
            this.keyPath = keyPath;
            this.keyName = keyName;
            this.value = value;
        }

        public String getKeyPath() {
            return keyPath;
        }

        public String getKeyName() {
            return keyName;
        }

        public String getValue() {
            return value;
        }
    }
}
