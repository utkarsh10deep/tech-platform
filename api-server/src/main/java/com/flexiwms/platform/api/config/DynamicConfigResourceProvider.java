package com.flexiwms.platform.api.config;


import io.dropwizard.configuration.ConfigurationSourceProvider;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static com.flexiwms.platform.infrastructure.utils.ConfigHelper.applySubstitutions;

public class DynamicConfigResourceProvider implements ConfigurationSourceProvider {

    private static final Logger log = LogManager.getLogger(DynamicConfigResourceProvider.class);

    private final String configValue;

    public DynamicConfigResourceProvider(final String configValue) {
        log.info("DropWizard Config Value:\n{}", configValue);
        this.configValue = applySubstitutions(configValue);
    }

    @Override
    public InputStream open(String path) throws IOException {
        return new ByteArrayInputStream(configValue.getBytes(StandardCharsets.UTF_8));
    }
}
