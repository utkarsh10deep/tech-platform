package com.flexiwms.platform.infrastructure.metrics.metricsBeans;

import com.flexiwms.platform.infrastructure.metrics.common.Metric;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import java.util.ArrayList;
import java.util.List;

import static com.flexiwms.platform.infrastructure.metrics.common.Category.GAUGE;
import static com.flexiwms.platform.infrastructure.metrics.common.Units.Default.NOT_SET;
import static com.flexiwms.platform.infrastructure.metrics.constants.MemoryMetricsConstants.*;

public class MemoryMetrics extends PlatformMetrics<MemoryMetrics> {

    private final static MemoryMetrics.Factory factory = new MemoryMetrics.Factory();

    private final static ObjectPool<MemoryMetrics> entityPool =
            ObjectPool.create("memoryMetrics", "MemoryMetrics", factory,
                    ObjectPool.PoolAttributes.create().setIsThreadSafe(true).setInitCapacity(8).setShouldPreAllocate(true));

    private final List<Metric> metricsCache = new ArrayList<>();

    private String name;
    private long initMemory;
    private long usedMemory;
    private long committedMemory;
    private long maxMemory;

    public static MemoryMetrics create() {
        final var memoryMetrics = entityPool.get();
        memoryMetrics.setMetricsRecordingTime();
        return memoryMetrics;
    }

    @Override
    public MemoryMetrics reset() {
        this.name = null;
        this.initMemory = 0L;
        this.usedMemory = 0L;
        this.committedMemory = 0L;
        this.maxMemory = 0L;
        this.metricsCache.clear();
        setMetricsRecordingTime(0);
        return this;
    }

    // --- Getters and Setters ---

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public long getInitMemory() { return initMemory; }
    public void setInitMemory(long initMemory) { this.initMemory = initMemory; }

    public long getUsedMemory() { return usedMemory; }
    public void setUsedMemory(long usedMemory) { this.usedMemory = usedMemory; }

    public long getCommittedMemory() { return committedMemory; }
    public void setCommittedMemory(long committedMemory) { this.committedMemory = committedMemory; }

    public long getMaxMemory() { return maxMemory; }
    public void setMaxMemory(long maxMemory) { this.maxMemory = maxMemory; }

    @Override
    public List<Metric> get(Metric.MetricBuilder metricBuilder) {
        final var metricsRecordingTimeUTC = getMetricsRecordingTimeUTC();

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(MEMORY_METRICS_GROUP)
                .withLabel(MEMORY_INIT_LABEL)
                .withValue(getInitMemory())
                .withTag(getName())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(MEMORY_METRICS_GROUP)
                .withLabel(MEMORY_USED_LABEL)
                .withValue(getUsedMemory())
                .withTag(getName())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(MEMORY_METRICS_GROUP)
                .withLabel(MEMORY_COMMITTED_LABEL)
                .withValue(getCommittedMemory())
                .withTag(getName())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(MEMORY_METRICS_GROUP)
                .withLabel(MEMORY_MAX_LABEL)
                .withValue(getMaxMemory())
                .withTag(getName())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        return this.metricsCache;
    }

    private final static class Factory implements ObjectPool.ObjectFactory<MemoryMetrics> {
        @Override
        public MemoryMetrics createItem(final ObjectPool.Disposer<MemoryMetrics> disposer) {
            return new MemoryMetrics().initialize(disposer);
        }

        @Override
        public MemoryMetrics[] createItemArray(int size) {
            return new MemoryMetrics[size];
        }
    }
}