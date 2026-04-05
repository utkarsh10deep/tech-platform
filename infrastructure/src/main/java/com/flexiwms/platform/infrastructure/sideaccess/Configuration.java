package com.flexiwms.platform.infrastructure.sideaccess;

import com.flexiwms.platform.infrastructure.utils.EnvironmentUtils;

import java.util.Optional;

public class Configuration {

    private Configuration() {}

    private static final String ENVIRONMENT_OPTION_A = "runtime.context.environment";
    private static final String ENVIRONMENT_OPTION_B = "runtime.context.environmentType";
    private static final String ENVIRONMENT_ENV_VARIABLE = "environment";
    private static final String DEFAULT_ENVIRONMENT = "prod";
    private static final String MESSAGE_PROCESSOR_ADDRESS_PREFIX = "http://flexiwms-platform-jobs-";
    private static final String MESSAGE_PROCESSOR_ADDRESS_POSTFIX = ".us.walmart.com/api/v1/replay/message";

    public static String getMessageProcessorAddress() {
        String environmentFallback = EnvironmentUtils.getSystemPropertyWithFallback(
                String.class,
                ENVIRONMENT_OPTION_A,
                EnvironmentUtils.getSystemPropertyWithFallback(
                        String.class,
                        ENVIRONMENT_OPTION_B,
                        DEFAULT_ENVIRONMENT
                )
        );

        String environment = Optional.ofNullable(System.getenv(ENVIRONMENT_ENV_VARIABLE))
                .orElse(environmentFallback);

        return MESSAGE_PROCESSOR_ADDRESS_PREFIX + environment + MESSAGE_PROCESSOR_ADDRESS_POSTFIX;
    }
}
