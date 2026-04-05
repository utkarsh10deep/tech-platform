package com.flexiwms.core.common;

import com.flexiwms.platform.infrastructure.logging.LogSettings;
import org.apache.logging.log4j.Level;

import java.util.Objects;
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
                    .map(Levels::parseLogLevelLine)
                    .filter(Objects::nonNull)
                    .forEach(level ->
                            LogSettings.getInstance()
                                    .changeLevel(level.getLogger(), level.getLevel())
                    );
        }

        /**
         * Accepts {@code LoggerName=LEVEL} (per line) or a single {@code LEVEL} for the root logger
         * (e.g. {@code -Dlogging.levels=WARN}).
         */
        private static LogLevel parseLogLevelLine(String line) {
            final var trimmed = line.trim();
            if (trimmed.isEmpty()) {
                return null;
            }
            if (!trimmed.contains(KEY_VALUE_SEPARATOR)) {
                final var level = Level.getLevel(trimmed);
                if (level == null) {
                    throw new IllegalArgumentException(
                            "logging.levels: invalid level '" + trimmed + "' (use e.g. INFO, WARN, or logger=LEVEL)");
                }
                return new LogLevel("", level);
            }
            final var kv = trimmed.split(KEY_VALUE_SEPARATOR, 2);
            final var loggerName = kv[0].trim();
            final var level = Level.getLevel(kv[1].trim());
            if (level == null) {
                throw new IllegalArgumentException(
                        "logging.levels: invalid level '" + kv[1].trim() + "' for logger '" + loggerName + "'");
            }
            return new LogLevel(loggerName, level);
        }
    }
}