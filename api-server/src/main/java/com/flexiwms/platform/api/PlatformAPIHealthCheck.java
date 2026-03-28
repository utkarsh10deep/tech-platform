package com.flexiwms.platform.api;

import com.codahale.metrics.health.HealthCheck;
import com.flexiwms.platform.api.config.PlatformAPISettings;

public class PlatformAPIHealthCheck extends HealthCheck {

    private final String version;

    public PlatformAPIHealthCheck(String version) {
        this.version = version;
    }

    @Override
    protected Result check() throws Exception {
        if (PlatformAPISettings.getInstance().getApiHealthFun().get()) {
            return Result.healthy("OK with version: " + this.version + ".");
        }

        return Result.unhealthy("API is Not Healthy! Version: " + this.version);
    }
}
