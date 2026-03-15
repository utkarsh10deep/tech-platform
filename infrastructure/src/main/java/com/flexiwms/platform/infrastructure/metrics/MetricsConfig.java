package com.flexiwms.platform.infrastructure.metrics;

public class MetricsConfig {

    private String metricsWriterSinkUri;
    private boolean metricsEnabled;
    private long metricsCollectionDurationInMs;
    private boolean printMetricsOnConsole;

    // Number of thread stats to print.
    private int threadsStatsToPrint = 2;

    public MetricsConfig(final boolean metricsEnabled) {
        this(metricsEnabled, null);
    }

    public MetricsConfig(final boolean metricsEnabled,
                         final String metricsWriterSinkUri) {
        this(metricsEnabled, metricsWriterSinkUri, 10000);
    }

    public MetricsConfig(final boolean metricsEnabled,
                         final String metricsWriterSinkUri,
                         final long metricsCollectionDurationInMs) {
        this.metricsWriterSinkUri = metricsWriterSinkUri;
        this.metricsEnabled = metricsEnabled;
        this.metricsCollectionDurationInMs = metricsCollectionDurationInMs;
    }

    public String getMetricsWriterSinkUri() {
        return metricsWriterSinkUri;
    }

    public MetricsConfig setMetricsWriterSinkUri(String metricsWriterSinkUri) {
        this.metricsWriterSinkUri = metricsWriterSinkUri;
        return this;
    }

    public boolean isMetricsEnabled() {
        return metricsEnabled;
    }

    public MetricsConfig setMetricsEnabled(boolean metricsEnabled) {
        this.metricsEnabled = metricsEnabled;
        return this;
    }

    public long getMetricsCollectionDurationInMs() {
        return metricsCollectionDurationInMs;
    }

    public MetricsConfig setMetricsCollectionDurationInMs(long metricsCollectionDurationInMs) {
        this.metricsCollectionDurationInMs = metricsCollectionDurationInMs;
        return this;
    }

    public boolean isPrintMetricsOnConsole() {
        return printMetricsOnConsole;
    }

    public MetricsConfig setPrintMetricsOnConsole(boolean printMetricsOnConsole) {
        this.printMetricsOnConsole = printMetricsOnConsole;
        return this;
    }

    public int getThreadsStatsToPrint() {
        return threadsStatsToPrint;
    }

    public MetricsConfig setThreadsStatsToPrint(int threadsStatsToPrint) {
        this.threadsStatsToPrint = threadsStatsToPrint;
        return this;
    }
}