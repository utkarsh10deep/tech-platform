package com.flexiwms.platform.api.config;

import com.codahale.metrics.health.HealthCheck;
import com.flexiwms.platform.api.PlatformAPIHealthCheck;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatformAPIConfigAndHealthTest {

    @Test
    void platformAPIConfig_versionRoundTrip() {
        PlatformAPIConfig cfg = new PlatformAPIConfig();
        cfg.setVersion("2.1.0");
        assertEquals("2.1.0", cfg.getVersion());
        assertNotNull(cfg.getSwagger());
    }

    @Test
    void platformAPIHealthCheck_healthyWhenApiHealthFunTrue() throws Exception {
        PlatformAPISettings.getInstance().setApiHealthFun(() -> true);
        PlatformAPIHealthCheck hc = new PlatformAPIHealthCheck("1.0.0");
        HealthCheck.Result result = hc.execute();
        assertTrue(result.isHealthy());
        assertTrue(result.getMessage().contains("1.0.0"));
    }

    @Test
    void platformAPIHealthCheck_unhealthyWhenApiHealthFunFalse() throws Exception {
        PlatformAPISettings.getInstance().setApiHealthFun(() -> false);
        PlatformAPIHealthCheck hc = new PlatformAPIHealthCheck("1.0.0");
        HealthCheck.Result result = hc.execute();
        assertFalse(result.isHealthy());
    }
}
