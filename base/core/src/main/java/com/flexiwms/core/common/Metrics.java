package com.flexiwms.core.common;


import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.metrics.MetricsCollector;
import com.flexiwms.platform.infrastructure.metrics.MetricsConfig;

public class Metrics {

    private Metrics() {
    }

    public static void setupAndStart(MetricsProperties metricsProperties) {
        final var metricsConfig =
                new MetricsConfig(
                        metricsProperties.getMetricsCollectionEnabled(),
                        metricsProperties.getMetricsSinkURI(),
                        metricsProperties.getMetricsCollectionDuration()
                ).setPrintMetricsOnConsole(
                                metricsProperties.getMetricsWritersStdoutEnabled()
                                        && !metricsProperties.getMetricsWritersPrometheusEnabled()
                                        && !metricsProperties.getMetricsWritersLogEnabled()
                        );

        Settings.getInstance().setMetricsConfig(metricsConfig);

        final var metricsCollector = MetricsCollector.getInstance();

        metricsCollector.start();
    }
}
