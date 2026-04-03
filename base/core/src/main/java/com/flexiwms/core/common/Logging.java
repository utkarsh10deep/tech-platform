package com.flexiwms.core.common;

import com.flexiwms.platform.infrastructure.logging.LogSettings;
import org.apache.logging.log4j.Level;

import java.util.stream.Stream;

public class Logging {

    private Logging() {
        throw new IllegalStateException("Utility class");
    }

    public static final String KEY_VALUE_SEPARATOR = "=";

    public static class LogLevel {
        private final String logger;
        private final Level level;

        LogLevel(final String logger, final Level level) {
            this.logger = logger;
            this.level = level;
        }

        public String getLogger() {
            return logger;
        }

        public Level getLevel() {
            return level;
        }
    }

    public static class Levels {

        private Levels() {
            throw new IllegalStateException("Utility class");
        }

        public static void setLoggingLevels(Stream<String> loggingLevels) {
            loggingLevels
                    .map(s -> {
                        final var kv = s.split(KEY_VALUE_SEPARATOR);
                        return new LogLevel(kv[0], Level.getLevel(kv[1]));
                    })
                    .forEach(level ->
                            LogSettings.getInstance()
                                    .changeLevel(level.getLogger(), level.getLevel())
                    );
        }
    }
}