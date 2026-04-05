package com.flexiwms.platform.infrastructure.logging;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.ConfigurationFactory;
import org.apache.logging.log4j.core.config.ConfigurationSource;
import org.apache.logging.log4j.core.config.Order;
import org.apache.logging.log4j.core.config.builder.api.ConfigurationBuilder;
import org.apache.logging.log4j.core.config.builder.api.LayoutComponentBuilder;
import org.apache.logging.log4j.core.config.builder.impl.BuiltConfiguration;

import java.net.URI;

@Order(50)
class CustomConfigFactory extends ConfigurationFactory {

    private static final String LOG_OUTPUT = "Stdout";
    private static final Level DEFAULT_LOG_LEVEL = Level.INFO;

    private final LogSettings.LogLayout logLayout;

    CustomConfigFactory(final LogSettings.LogLayout logLayout) {
        this.logLayout = logLayout;
    }

    private void addRootLogger(final ConfigurationBuilder<BuiltConfiguration> builder) {
        final var rootLogger = builder.newRootLogger(DEFAULT_LOG_LEVEL);
        rootLogger.add(builder.newAppenderRef(LOG_OUTPUT));
        rootLogger.addAttribute("additivity", false);
        builder.add(rootLogger);
    }

    private void addKeyValuePairComponent(
            final LayoutComponentBuilder layout,
            final ConfigurationBuilder<BuiltConfiguration> builder,
            String key,
            String value) {

        layout.addComponent(builder.newKeyValuePair(key, value));
    }

    private void injectCorrelationIdInLayout(
            final LayoutComponentBuilder layout,
            final ConfigurationBuilder<BuiltConfiguration> builder) {

        switch (logLayout) {

            case PATTERN_LAYOUT:
                layout.addAttribute(
                        "pattern",
                        "%d{yyyy-MM-dd HH:mm:ss.SSS}|%p|%c{1}|%X{correlationId}|%m%n"
                );
                break;

            case JSON_LAYOUT:

                // adds the thread context map to the json message
                layout.addAttribute("properties", true);

                // Single-line JSON by default; use -DlogJsonPretty=true for indented, multi-line JSON
                final boolean jsonCompact =
                        !Boolean.parseBoolean(System.getProperty("logJsonPretty", "false"));
                layout.addAttribute("compact", jsonCompact);

                // add newline at end
                layout.addAttribute("eventEol", true);

                // add readable timestamp
                addKeyValuePairComponent(
                        layout,
                        builder,
                        "timestamp",
                        "$${date:yyyy-MM-dd HH:mm:ss.SSS}"
                );

                break;

            default:
                break;
        }
    }

    private void addLayout(final ConfigurationBuilder<BuiltConfiguration> builder) {
        final var pluginName = "Console";
        final var console = builder.newAppender(LOG_OUTPUT, pluginName);
        final var layout = builder.newLayout(logLayout.toString());

        injectCorrelationIdInLayout(layout, builder);

        console.add(layout);
        builder.add(console);
    }

    private Configuration createConfiguration(final ConfigurationBuilder<BuiltConfiguration> builder) {
        addRootLogger(builder);
        addLayout(builder);
        return builder.build();
    }

    @Override
    public Configuration getConfiguration(final LoggerContext loggerContext,
                                          final ConfigurationSource source) {
        return getConfiguration(loggerContext, source.toString(), null);
    }

    @Override
    public Configuration getConfiguration(final LoggerContext loggerContext,
                                          final String name,
                                          final URI configLocation) {

        final var builder = newConfigurationBuilder();
        return createConfiguration(builder);
    }

    @Override
    protected String[] getSupportedTypes() {
        return new String[] {"*"};
    }

}
