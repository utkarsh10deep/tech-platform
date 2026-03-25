package com.flexiwms.platform.infrastructure.exceptions;

public class MissingConfigurationException extends RuntimeException{
    public MissingConfigurationException(final String configName) {
        super("Configuration is missing in the specified config store; name=" + configName);
    }
}
