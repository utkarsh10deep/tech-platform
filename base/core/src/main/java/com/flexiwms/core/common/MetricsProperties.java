package com.flexiwms.core.common;

import java.util.Set;

public class MetricsProperties {

    private final Boolean isMetricsCollectionEnabled;
    private final String metricsSinkURI;
    private final Long metricsCollectionDuration;
    private final Integer metricsThreadStatsToPrint;
    private final Set<String> logWriterWhitelistLabels;
    private final Boolean isMetricsWritersStdoutEnabled;
    private final Boolean isMetricsWritersPrometheusEnabled;
    private final Boolean isMetricsWritersLogEnabled;

    public MetricsProperties(Boolean isMetricsCollectionEnabled,
                             String metricsSinkURI,
                             Long metricsCollectionDuration,
                             Integer metricsThreadStatsToPrint,
                             Set<String> logWriterWhitelistLabels,
                             Boolean isMetricsWritersStdoutEnabled,
                             Boolean isMetricsWritersPrometheusEnabled,
                             Boolean isMetricsWritersLogEnabled) {

        this.isMetricsCollectionEnabled = isMetricsCollectionEnabled;
        this.metricsSinkURI = metricsSinkURI;
        this.metricsCollectionDuration = metricsCollectionDuration;
        this.metricsThreadStatsToPrint = metricsThreadStatsToPrint;
        this.logWriterWhitelistLabels = logWriterWhitelistLabels;
        this.isMetricsWritersStdoutEnabled = isMetricsWritersStdoutEnabled;
        this.isMetricsWritersPrometheusEnabled = isMetricsWritersPrometheusEnabled;
        this.isMetricsWritersLogEnabled = isMetricsWritersLogEnabled;
    }

    public Boolean getMetricsCollectionEnabled() {
        return this.isMetricsCollectionEnabled;
    }

    public String getMetricsSinkURI() {
        return this.metricsSinkURI;
    }

    public Long getMetricsCollectionDuration() {
        return this.metricsCollectionDuration;
    }

    public Integer getMetricsThreadStatsToPrint() {
        return this.metricsThreadStatsToPrint;
    }

    public Set<String> getLogWriterWhitelistLabels() {
        return this.logWriterWhitelistLabels;
    }

    public Boolean getMetricsWritersStdoutEnabled() {
        return this.isMetricsWritersStdoutEnabled;
    }

    public Boolean getMetricsWritersPrometheusEnabled() {
        return this.isMetricsWritersPrometheusEnabled;
    }

    public Boolean getMetricsWritersLogEnabled() {
        return this.isMetricsWritersLogEnabled;
    }

    public static class MetricsPropertiesBuilder {

        private Boolean isMetricsCollectionEnabled;
        private String metricsSinkURI;
        private Long metricsCollectionDuration;
        private Integer metricsThreadStatsToPrint;
        private Set<String> logWriterWhitelistLabels;
        private Boolean isMetricsWritersStdoutEnabled;
        private Boolean isMetricsWritersPrometheusEnabled;
        private Boolean isMetricsWritersLogEnabled;

        public MetricsPropertiesBuilder withMetricsCollectionEnabled(final Boolean isMetricsCollectionEnabled) {
            this.isMetricsCollectionEnabled = isMetricsCollectionEnabled;
            return this;
        }

        public MetricsPropertiesBuilder withMetricsSinkURI(final String metricsSinkURI) {
            this.metricsSinkURI = metricsSinkURI;
            return this;
        }

        public MetricsPropertiesBuilder withMetricsCollectionDuration(final Long metricsCollectionDuration) {
            this.metricsCollectionDuration = metricsCollectionDuration;
            return this;
        }

        public MetricsPropertiesBuilder withMetricsThreadStatsToPrint(final Integer metricsThreadStatsToPrint) {
            this.metricsThreadStatsToPrint = metricsThreadStatsToPrint;
            return this;
        }

        public MetricsPropertiesBuilder withLogWriterWhitelistLabels(final Set<String> logWriterWhitelistLabels) {
            this.logWriterWhitelistLabels = logWriterWhitelistLabels;
            return this;
        }

        public MetricsPropertiesBuilder withMetricsWritersStdoutEnabled(final Boolean isMetricsWritersStdoutEnabled) {
            this.isMetricsWritersStdoutEnabled = isMetricsWritersStdoutEnabled;
            return this;
        }

        public MetricsPropertiesBuilder withMetricsWritersPrometheusEnabled(final Boolean isMetricsWritersPrometheusEnabled) {
            this.isMetricsWritersPrometheusEnabled = isMetricsWritersPrometheusEnabled;
            return this;
        }

        public MetricsPropertiesBuilder withMetricsWritersLogEnabled(final Boolean isMetricsWritersLogEnabled) {
            this.isMetricsWritersLogEnabled = isMetricsWritersLogEnabled;
            return this;
        }

        public MetricsProperties build() {
            return new MetricsProperties(
                    isMetricsCollectionEnabled,
                    metricsSinkURI,
                    metricsCollectionDuration,
                    metricsThreadStatsToPrint,
                    logWriterWhitelistLabels,
                    isMetricsWritersStdoutEnabled,
                    isMetricsWritersPrometheusEnabled,
                    isMetricsWritersLogEnabled
            );
        }
    }
}
