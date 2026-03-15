package com.flexiwms.platform.infrastructure.logging;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.ConfigurationFactory;
import org.apache.logging.log4j.core.config.ConfigurationSource;
import org.apache.logging.log4j.core.config.Configurator;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static com.google.common.base.Preconditions.checkNotNull;

public class LogSettings {

    private static final LogSettings instance = new LogSettings();

    private Map<String, String> staticAdditionalEntries;

    private LogSettings() {
        this.staticAdditionalEntries = new HashMap<>();
    }

    public static LogSettings getInstance() {
        return instance;
    }

    public LogSettings configureLogger(final LogLayout logLayout) {
        ConfigurationFactory.setConfigurationFactory(new CustomConfigFactory(logLayout));
        return this;
    }

    public LogSettings configureLogger(final String configuration) throws IOException {
        final var inputStream =
                new ByteArrayInputStream(configuration.getBytes(StandardCharsets.UTF_8));

        final var source = new ConfigurationSource(inputStream);

        Configurator.initialize(null, source);

        return this;
    }

    public LogSettings changeLevel(final String className, final Level level) {
        Configurator.setAllLevels(className, level);
        return this;
    }

    public Map<String, String> getStaticAdditionalEntries() {
        return staticAdditionalEntries;
    }

    public LogSettings setStaticAdditionalEntries(final Map<String, String> staticAdditionalEntries) {
        checkNotNull(staticAdditionalEntries);
        this.staticAdditionalEntries = staticAdditionalEntries;
        return this;
    }

    public enum LogLayout {

        JSON_LAYOUT,
        PATTERN_LAYOUT;

        @Override
        public String toString() {
            if (this == JSON_LAYOUT) return "ExtendedJsonLayout";
            if (this == PATTERN_LAYOUT) return "PatternLayout";
            return LogLayout.class.getTypeName();
        }
    }
}
