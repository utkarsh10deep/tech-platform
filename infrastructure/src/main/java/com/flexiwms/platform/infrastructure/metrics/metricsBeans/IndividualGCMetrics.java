package com.flexiwms.platform.infrastructure.metrics.metricsBeans;

import com.flexiwms.platform.infrastructure.metrics.common.Metric;
import com.flexiwms.platform.infrastructure.metrics.common.Metric.MetricBuilder;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import java.util.ArrayList;
import java.util.List;

import static com.flexiwms.platform.infrastructure.metrics.common.Category.GAUGE;
import static com.flexiwms.platform.infrastructure.metrics.common.Units.Default.NOT_SET;
import static com.flexiwms.platform.infrastructure.metrics.common.Units.TimeUnit.MILLISECONDS;
import static com.flexiwms.platform.infrastructure.metrics.constants.MemoryMetricsConstants.GC_COLLECTION_COUNT_LABEL;
import static com.flexiwms.platform.infrastructure.metrics.constants.MemoryMetricsConstants.GC_COLLECTION_TIME_LABEL;
import static com.flexiwms.platform.infrastructure.metrics.constants.MemoryMetricsConstants.GC_METRICS_GROUP;

public class IndividualGCMetrics extends PlatformMetrics<IndividualGCMetrics> {

    final private static IndividualGCMetrics.Factory factory = new IndividualGCMetrics.Factory();

    final private static ObjectPool<IndividualGCMetrics> entityPool =
            ObjectPool.create(
                    "individualGCMetrics",
                    "IndividualGCMetrics",
                    factory,
                    ObjectPool.PoolAttributes.create()
                            .setIsThreadSafe(true)
                            .setInitCapacity(8)
                            .setShouldPreAllocate(true)
            );

    private final List<Metric> metricsCache = new ArrayList<>();

    private String collectorName;
    private long collectionTime;
    private long collectionCount;

    public static IndividualGCMetrics create() {
        final var individualGCMetrics = entityPool.get();
        individualGCMetrics.setMetricsRecordingTime();
        return individualGCMetrics;
    }

    @Override
    public IndividualGCMetrics reset() {
        this.collectionCount = 0L;
        this.collectionTime = 0L;
        this.collectorName = "";
        this.metricsCache.clear();
        setMetricsRecordingTime(0);
        return this;
    }

    public String getCollectorName() {
        return collectorName;
    }

    public void setCollectorName(String collectorName) {
        this.collectorName = collectorName;
    }

    public Long getCollectionTime() {
        return collectionTime;
    }

    public void setCollectionTime(long collectionTime) {
        this.collectionTime = collectionTime;
    }

    public Long getCollectionCount() {
        return collectionCount;
    }

    public void setCollectionCount(long collectionCount) {
        this.collectionCount = collectionCount;
    }

    @Override
    public List<Metric> get(MetricBuilder metricBuilder) {

        final var metricsRecordingTimeUTC = getMetricsRecordingTimeUTC();

        Metric collectionCountMetric =
                MetricBuilder.aMetric().withPartialBuilder(metricBuilder)
                        .withCategory(GAUGE)
                        .withGroup(GC_METRICS_GROUP)
                        .withLabel(GC_COLLECTION_COUNT_LABEL)
                        .withValue(collectionCount)
                        .withTag(collectorName)
                        .withUnit(NOT_SET)
                        .withMetricsRecordingTime(metricsRecordingTimeUTC)
                        .build();

        this.metricsCache.add(collectionCountMetric);

        Metric collectionTimeMetric =
                MetricBuilder.aMetric().withPartialBuilder(metricBuilder)
                        .withCategory(GAUGE)
                        .withGroup(GC_METRICS_GROUP)
                        .withLabel(GC_COLLECTION_TIME_LABEL)
                        .withValue(collectionTime)
                        .withTag(collectorName)
                        .withUnit(MILLISECONDS)
                        .withMetricsRecordingTime(metricsRecordingTimeUTC)
                        .build();

        this.metricsCache.add(collectionTimeMetric);

        return this.metricsCache;
    }

    /**
     * Factory for creating Objects. If any class wants to use the pool they need to define factory
     * and implement methods.
     */
    private final static class Factory implements ObjectPool.ObjectFactory<IndividualGCMetrics> {

        @Override
        public IndividualGCMetrics createItem(final ObjectPool.Disposer<IndividualGCMetrics> disposer) {
            return new IndividualGCMetrics().initialize(disposer);
        }

        @Override
        public IndividualGCMetrics[] createItemArray(int size) {
            return new IndividualGCMetrics[size];
        }
    }
}

