package com.flexiwms.platform.infrastructure.healthcheck;

import com.flexiwms.platform.infrastructure.utils.EnvironmentUtils;

public class Configuration {

    private static final String ORG_NAME =
            EnvironmentUtils.getSystemPropertyWithFallback(String.class, "org.name", "flexiwms");

    public static final String DEFAULT_HEALTH_ENDPOINT = "/platform/health";

    private static final String SERVICE_HEALTH_ENDPOINT =
            ORG_NAME + ".platform.service.healthcheck.endpoint";

    private static final String SERVICE_READINESS_ENDPOINT =
            ORG_NAME + ".platform.service.readiness.endpoint";

    private static final String SERVICE_LOG_LEVEL_UPDATE_ENDPOINT =
            ORG_NAME + ".platform.service.loglevelupdate.endpoint";

    private static final String HEALTH_SERVER_PORT =
            ORG_NAME + ".platform.service.healthcheck.port";

    private static final String HEALTH_SERVER_ENABLED =
            ORG_NAME + ".platform.service.healthcheck.enabled";

    private static final String HEALTH_SERVER_BLOCKING =
            ORG_NAME + ".platform.service.healthcheck.blocking";

    private static final String HEALTH_RESPONSE = "OK";

    private static final int DEFAULT_SERVER_PORT = 8000;

    private Configuration() {
    }

    public static String getServiceHealthEndpoint() {
        return SERVICE_HEALTH_ENDPOINT;
    }

    public static String getServiceReadinessEndpoint() {
        return SERVICE_READINESS_ENDPOINT;
    }

    public static String getServiceLogLevelUpdateEndpoint() {
        return SERVICE_LOG_LEVEL_UPDATE_ENDPOINT;
    }

    public static String getHealthServerPort() {
        return HEALTH_SERVER_PORT;
    }

    public static String getHealthServerEnabled() {
        return HEALTH_SERVER_ENABLED;
    }

    public static String getHealthServerBlocking() {
        return HEALTH_SERVER_BLOCKING;
    }

    public static String getDefaultHealthEndpoint() {
        return DEFAULT_HEALTH_ENDPOINT;
    }

    public static String getHealthResponse() {
        return HEALTH_RESPONSE;
    }

    public static int getDefaultServerPort() {
        return DEFAULT_SERVER_PORT;
    }

    static String getOrgName() {
        return ORG_NAME;
    }
}
