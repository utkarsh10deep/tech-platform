package com.flexiwms.platform.infrastructure.config;

import com.typesafe.config.Config;
import com.typesafe.config.ConfigFactory;

import java.util.Properties;

public final class Configs {

    private Configs() {
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    public static final class Builder {
        private Config config = ConfigFactory.empty();

        public Builder withSystemEnvironment() {
            config = ConfigFactory.parseMap(System.getenv()).withFallback(config);
            return this;
        }

        public Builder withSystemProperties() {
            // Use parseProperties, not parseMap: dotted keys (e.g. java.version) must follow
            // Properties semantics; parseMap can produce invalid overlapping paths for Typesafe Config.
            config = ConfigFactory.parseProperties(System.getProperties()).withFallback(config);
            return this;
        }

        public Builder withProperties(final Properties properties) {
            config = ConfigFactory.parseProperties(properties).withFallback(config);
            return this;
        }

        public Builder withResource(final String resourceName) {
            config = ConfigFactory.parseResourcesAnySyntax(resourceName).withFallback(config);
            return this;
        }

        public Builder withConfig(final Config existingConfig) {
            config = existingConfig.withFallback(config);
            return this;
        }

        public Config build() {
            return config.resolve();
        }
    }
}
