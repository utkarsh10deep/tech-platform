package com.flexiwms.platform.infrastructure.metrics.metricsBeans;

import com.flexiwms.platform.infrastructure.metrics.common.Metric;
import com.flexiwms.platform.infrastructure.metrics.constants.DisruptorMetricConstants;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import java.util.ArrayList;
import java.util.List;

import static com.flexiwms.platform.infrastructure.metrics.common.Category.GAUGE;
import static com.flexiwms.platform.infrastructure.metrics.common.Units.Default.NOT_SET;

public class IndividualDisruptorMetrics extends PlatformMetrics<IndividualDisruptorMetrics> {

    private static final IndividualDisruptorMetrics.Factory factory = new IndividualDisruptorMetrics.Factory();

    private static final ObjectPool<IndividualDisruptorMetrics> entityPool =
            ObjectPool.create(
                    "individualDisruptorMetrics",
                    "IndividualDisruptorMetrics",
                    factory,
                    ObjectPool.PoolAttributes.create()
                            .setIsThreadSafe(true)
                            .setInitCapacity(8)
                            .setShouldPreAllocate(true)
            );

    private final List<Metric> metricsCache = new ArrayList<>();

    private String disruptorName;
    private long initialSize;
    private long currentSize;
    private String waitStrategy;
    private int numOfConsumers;

    public static IndividualDisruptorMetrics create() {
        final var disruptorMetrics = entityPool.get();
        disruptorMetrics.setMetricsRecordingTime();
        return disruptorMetrics;
    }

    @Override
    public IndividualDisruptorMetrics reset() {
        this.disruptorName = null;
        this.initialSize = 0;
        this.currentSize = 0;
        this.waitStrategy = null;
        this.numOfConsumers = 0;
        this.metricsCache.clear();
        setMetricsRecordingTime(0);
        return this;
    }

    public String getDisruptorName() {
        return disruptorName;
    }

    public void setDisruptorName(String disruptorName) {
        this.disruptorName = disruptorName;
    }

    public long getInitialSize() {
        return initialSize;
    }

    public void setInitialSize(long initialSize) {
        this.initialSize = initialSize;
    }

    public long getCurrentSize() {
        return currentSize;
    }

    public void setCurrentSize(long currentSize) {
        this.currentSize = currentSize;
    }

    public String getWaitStrategy() {
        return waitStrategy;
    }

    public void setWaitStrategy(String waitStrategy) {
        this.waitStrategy = waitStrategy;
    }

    public int getNumOfConsumers() {
        return numOfConsumers;
    }

    public void setNumOfConsumers(int numOfConsumers) {
        this.numOfConsumers = numOfConsumers;
    }

    @Override
    public List<Metric> get(Metric.MetricBuilder metricBuilder) {

        final var metricsRecordingTimeUTC = getMetricsRecordingTimeUTC();

        Metric initialSizeValue =
                Metric.MetricBuilder.aMetric().withPartialBuilder(metricBuilder)
                        .withCategory(GAUGE)
                        .withGroup(DisruptorMetricConstants.DISRUPTOR_METRICS_GROUP)
                        .withLabel(DisruptorMetricConstants.DISRUPTOR_INITIAL_SIZE_LABEL)
                        .withValue(getInitialSize())
                        .withMetricsRecordingTime(metricsRecordingTimeUTC)
                        .withTag(getDisruptorName())
                        .withUnit(NOT_SET)
                        .build();

        this.metricsCache.add(initialSizeValue);

        Metric currentSizeValue =
                Metric.MetricBuilder.aMetric().withPartialBuilder(metricBuilder)
                        .withCategory(GAUGE)
                        .withGroup(DisruptorMetricConstants.DISRUPTOR_METRICS_GROUP)
                        .withLabel(DisruptorMetricConstants.DISRUPTOR_CURRENT_SIZE_LABEL)
                        .withValue(getCurrentSize())
                        .withMetricsRecordingTime(metricsRecordingTimeUTC)
                        .withTag(getDisruptorName())
                        .withUnit(NOT_SET)
                        .build();

        this.metricsCache.add(currentSizeValue);

        Metric numProducers =
                Metric.MetricBuilder.aMetric().withPartialBuilder(metricBuilder)
                        .withCategory(GAUGE)
                        .withGroup(DisruptorMetricConstants.DISRUPTOR_METRICS_GROUP)
                        .withLabel(DisruptorMetricConstants.DISRUPTOR_NUM_OF_CONSUMERS_LABEL)
                        .withValue(getNumOfConsumers())
                        .withMetricsRecordingTime(metricsRecordingTimeUTC)
                        .withTag(getDisruptorName())
                        .withUnit(NOT_SET)
                        .build();

        this.metricsCache.add(numProducers);

        return this.metricsCache;
    }

    /**
     * Factory for creating Objects. If any class wants to use the pool they need to define factory
     * and implement methods.
     */
    private static final class Factory implements ObjectPool.ObjectFactory<IndividualDisruptorMetrics> {

        @Override
        public IndividualDisruptorMetrics createItem(final ObjectPool.Disposer<IndividualDisruptorMetrics> disposer) {
            return new IndividualDisruptorMetrics().initialize(disposer);
        }

        @Override
        public IndividualDisruptorMetrics[] createItemArray(int size) {
            return new IndividualDisruptorMetrics[size];
        }
    }
}

