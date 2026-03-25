package com.flexiwms.platform.infrastructure.metrics.metricsBeans;

import com.flexiwms.platform.infrastructure.metrics.common.Metric;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import java.util.ArrayList;
import java.util.List;

import static com.flexiwms.platform.infrastructure.metrics.common.Category.GAUGE;
import static com.flexiwms.platform.infrastructure.metrics.common.Units.Default.NOT_SET;
import static com.flexiwms.platform.infrastructure.metrics.constants.ThroughputMetricConstants.*;

public class IndividualThroughputMetrics extends PlatformMetrics<IndividualThroughputMetrics> {

    private static final IndividualThroughputMetrics.Factory factory = new IndividualThroughputMetrics.Factory();

    private static final ObjectPool<IndividualThroughputMetrics> entityPool =
            ObjectPool.create("individualThroughputMetrics", "IndividualThroughputMetrics", factory,
                    ObjectPool.PoolAttributes.create().setIsThreadSafe(true).setInitCapacity(8).setShouldPreAllocate(true));

    private final List<Metric> metricsCache = new ArrayList<>();

    private String throughputName;
    private long count;
    /** Throughput counts from {@link com.flexiwms.platform.infrastructure.metrics.MetricsCollector} decode/write paths. */
    private long decodeThroughputCount;
    private long writeThroughputCount;
    private double meanRate;
    private double oneMinuteRate;
    private double fiveMinuteRate;
    private double fifteenMinuteRate;

    public static IndividualThroughputMetrics create() {
        final var individualThroughputMetrics = entityPool.get();
        individualThroughputMetrics.setMetricsRecordingTime();
        return individualThroughputMetrics;
    }

    @Override
    public IndividualThroughputMetrics reset() {
        this.throughputName = null;
        this.count = 0L;
        this.meanRate = 0.0;
        this.oneMinuteRate = 0.0;
        this.fiveMinuteRate = 0.0;
        this.fifteenMinuteRate = 0.0;
        this.decodeThroughputCount = 0L;
        this.writeThroughputCount = 0L;
        this.metricsCache.clear();
        setMetricsRecordingTime(0);
        return this;
    }

    // --- Getters and Setters ---

    public String getThroughputName() { return throughputName; }
    public void setThroughputName(String throughputName) { this.throughputName = throughputName; }

    public void setPipelineName(final String pipelineName) {
        setThroughputName(pipelineName);
    }

    public void setThroughputNumberDecode(final long decodeThroughputCount) {
        this.decodeThroughputCount = decodeThroughputCount;
    }

    public void setThroughputNumberWrite(final long writeThroughputCount) {
        this.writeThroughputCount = writeThroughputCount;
    }

    public long getCount() { return count; }
    public void setCount(long count) { this.count = count; }

    public double getMeanRate() { return meanRate; }
    public void setMeanRate(double meanRate) { this.meanRate = meanRate; }

    public double getOneMinuteRate() { return oneMinuteRate; }
    public void setOneMinuteRate(double oneMinuteRate) { this.oneMinuteRate = oneMinuteRate; }

    public double getFiveMinuteRate() { return fiveMinuteRate; }
    public void setFiveMinuteRate(double fiveMinuteRate) { this.fiveMinuteRate = fiveMinuteRate; }

    public double getFifteenMinuteRate() { return fifteenMinuteRate; }
    public void setFifteenMinuteRate(double fifteenMinuteRate) { this.fifteenMinuteRate = fifteenMinuteRate; }

    @Override
    public List<Metric> get(Metric.MetricBuilder metricBuilder) {
        final var metricsRecordingTimeUTC = getMetricsRecordingTimeUTC();

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THROUGHPUT_METRICS_GROUP)
                .withLabel(THROUGHPUT_COUNT_LABEL)
                .withValue(getCount())
                .withTag(getThroughputName())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THROUGHPUT_METRICS_GROUP)
                .withLabel(THROUGHPUT_DECODE_COUNT_LABEL)
                .withValue(decodeThroughputCount)
                .withTag(getThroughputName())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THROUGHPUT_METRICS_GROUP)
                .withLabel(THROUGHPUT_WRITE_COUNT_LABEL)
                .withValue(writeThroughputCount)
                .withTag(getThroughputName())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THROUGHPUT_METRICS_GROUP)
                .withLabel(THROUGHPUT_MEAN_RATE_LABEL)
                .withValue((long) getMeanRate())
                .withTag(getThroughputName())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THROUGHPUT_METRICS_GROUP)
                .withLabel(THROUGHPUT_ONE_MINUTE_RATE_LABEL)
                .withValue((long) getOneMinuteRate())
                .withTag(getThroughputName())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THROUGHPUT_METRICS_GROUP)
                .withLabel(THROUGHPUT_FIVE_MINUTE_RATE_LABEL)
                .withValue((long) getFiveMinuteRate())
                .withTag(getThroughputName())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THROUGHPUT_METRICS_GROUP)
                .withLabel(THROUGHPUT_FIFTEEN_MINUTE_RATE_LABEL)
                .withValue((long) getFifteenMinuteRate())
                .withTag(getThroughputName())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        return this.metricsCache;
    }

    private static final class Factory implements ObjectPool.ObjectFactory<IndividualThroughputMetrics> {
        @Override
        public IndividualThroughputMetrics createItem(final ObjectPool.Disposer<IndividualThroughputMetrics> disposer) {
            return new IndividualThroughputMetrics().initialize(disposer);
        }

        @Override
        public IndividualThroughputMetrics[] createItemArray(int size) {
            return new IndividualThroughputMetrics[size];
        }
    }
}
