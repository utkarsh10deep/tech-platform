package com.flexiwms.platform.infrastructure.metrics.metricsBeans;

import com.flexiwms.platform.infrastructure.utils.EnvironmentUtils;

// TODO: This class should be refactored or completely removed so that there is nothing about facilities within Platform
public class AppInformation {

    private static final String FACILITY_ID = "flexiwms.service.fcid";
    private static final String ENVIRONMENT_TYPE = "environment";

    private String facilityId;
    private String environmentType;

    public static AppInformation get() {
        final var appInformation = new AppInformation();

        appInformation.facilityId =
                EnvironmentUtils.getSystemPropertyWithFallback(String.class, FACILITY_ID, "none");

        appInformation.environmentType =
                EnvironmentUtils.getSystemPropertyWithFallback(String.class, ENVIRONMENT_TYPE, "DEV");

        return appInformation;
    }

    public String getFacilityId() {
        return facilityId;
    }

    public String getEnvironmentType() {
        return environmentType;
    }
}

