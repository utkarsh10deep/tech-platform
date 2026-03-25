package com.flexiwms.platform.infrastructure.metrics.metricsBeans;

import com.flexiwms.platform.infrastructure.metrics.common.Metric;
import com.flexiwms.platform.infrastructure.metrics.common.Metric.MetricBuilder;

import java.util.ArrayList;
import java.util.List;

public final class MetricsPacker {

    private long collectionStartTimeMillis;
    private long collectionDurationNanos;
    private List<IndividualGCMetrics> gcMetricsList;
    private List<IndividualAppMetrics> appMetricsList;
    private List<IndividualThreadMetrics> threadMetricsList;
    private AppInformation appInformation;
    private List<APICallMetrics> apiCallMetricsList;
    private List<IndividualPoolMetrics> poolMetricsList;
    private List<IndividualDisruptorMetrics> disruptorMetricsList;
    private List<IndividualThroughputMetrics> throughputMetricsList;
    private List<MemoryMetrics> memoryMetricsList;

    private List<Metric> metricsList;

    public MetricsPacker() { this.metricsList = new ArrayList<>(); }

    public final List<MemoryMetrics> getMemoryMetrics() { return memoryMetricsList; }

    public MetricsPacker setMemoryMetrics(final List<MemoryMetrics> memoryMetricsList) {
        this.memoryMetricsList = memoryMetricsList;
        return this;
    }

    public final long getCollectionStartTimeMillis() { return collectionStartTimeMillis; }

    public MetricsPacker setCollectionStartTimeMillis(long collectionStartTimeMillis) {
        this.collectionStartTimeMillis = collectionStartTimeMillis;
        return this;
    }

    public final long getCollectionDurationNanos() { return collectionDurationNanos; }

    public MetricsPacker setCollectionDurationNanos(long collectionDurationNanos) {
        this.collectionDurationNanos = collectionDurationNanos;
        return this;
    }

    public AppInformation getAppInformation() { return appInformation; }

    public MetricsPacker setAppInformation(AppInformation appInformation) {
        this.appInformation = appInformation;
        return this;
    }

    public List<IndividualGCMetrics> getGcMetricsList() { return gcMetricsList; }

    public MetricsPacker setGcMetricsList(List<IndividualGCMetrics> gcMetricsList) {
        this.gcMetricsList = gcMetricsList;
        return this;
    }

    public List<IndividualAppMetrics> getAppMetricsList() { return appMetricsList; }

    public MetricsPacker setAppMetricsList(List<IndividualAppMetrics> appMetricsList) {
        this.appMetricsList = appMetricsList;
        return this;
    }

    public List<IndividualThreadMetrics> getThreadMetricsList() { return threadMetricsList; }

    public MetricsPacker setThreadMetricsList(List<IndividualThreadMetrics> threadMetricsList) {
        this.threadMetricsList = threadMetricsList;
        return this;
    }

    public List<APICallMetrics> getApiCallMetricsList() { return apiCallMetricsList; }

    public MetricsPacker setApiCallMetricsList(List<APICallMetrics> apiCallMetricsList) {
        this.apiCallMetricsList = apiCallMetricsList;
        return this;
    }

    public List<IndividualPoolMetrics> getPoolMetricsList() { return poolMetricsList; }

    public MetricsPacker setPoolMetricsList(List<IndividualPoolMetrics> poolMetricsList) {
        this.poolMetricsList = poolMetricsList;
        return this;
    }

    public List<IndividualDisruptorMetrics> getDisruptorMetricsList() { return disruptorMetricsList; }

    public MetricsPacker setDisruptorMetricsList(List<IndividualDisruptorMetrics> disruptorMetricsList) {
        this.disruptorMetricsList = disruptorMetricsList;
        return this;
    }

    public List<IndividualThroughputMetrics> getThroughputMetricsList() { return throughputMetricsList; }

    public MetricsPacker setThroughputMetricsList(List<IndividualThroughputMetrics> throughputMetricsList) {
        this.throughputMetricsList = throughputMetricsList;
        return this;
    }

    public final void dispose() {
        this.metricsList.forEach(Metric::dispose);
        this.metricsList.clear();
    }

    public final List<Metric> getMetrics() {
        final var partialMetricBuilder = getMetricBuilderWithAppInfo();

        this.memoryMetricsList.forEach(memoryMetrics ->
                memoryMetrics.get(partialMetricBuilder).forEach(metric -> this.metricsList.add(metric)));

        this.gcMetricsList.forEach(individualGCMetrics ->
                individualGCMetrics.get(partialMetricBuilder).forEach(metric -> this.metricsList.add(metric)));

        this.appMetricsList.forEach(individualAppMetrics ->
                individualAppMetrics.get(partialMetricBuilder).forEach(metric -> this.metricsList.add(metric)));

        this.threadMetricsList.forEach(individualThreadMetrics ->
                individualThreadMetrics.get(partialMetricBuilder).forEach(metric -> this.metricsList.add(metric)));

        this.poolMetricsList.forEach(individualPoolMetrics ->
                individualPoolMetrics.get(partialMetricBuilder).forEach(metric -> this.metricsList.add(metric)));

        this.apiCallMetricsList.forEach(apiCallMetrics ->
                apiCallMetrics.get(partialMetricBuilder).forEach(metric -> this.metricsList.add(metric)));

        this.disruptorMetricsList.forEach(individualDisruptorMetrics ->
                individualDisruptorMetrics.get(partialMetricBuilder).forEach(metric -> this.metricsList.add(metric)));

        this.throughputMetricsList.forEach(throughputMetrics ->
                throughputMetrics.get(partialMetricBuilder).forEach(metric -> this.metricsList.add(metric)));

        partialMetricBuilder.dispose();

        return this.metricsList;
    }

    private MetricBuilder getMetricBuilderWithAppInfo() {
        long collectionStartTimeMillisValue = getCollectionStartTimeMillis();
        return MetricBuilder.aMetric()
                .withFacilityId(appInformation.getFacilityId())
                .withEnvironmentType(appInformation.getEnvironmentType())
                .withCollectionTime(collectionStartTimeMillisValue);
    }
}
