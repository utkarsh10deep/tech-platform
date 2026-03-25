package com.flexiwms.platform.infrastructure.metrics.metricsBeans;

import com.flexiwms.platform.infrastructure.metrics.common.Metric;
import com.flexiwms.platform.infrastructure.metrics.common.Metric.MetricBuilder;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import java.util.ArrayList;
import java.util.List;

import static com.flexiwms.platform.infrastructure.metrics.common.Category.GAUGE;
import static com.flexiwms.platform.infrastructure.metrics.common.Units.Default.NOT_SET;
import static com.flexiwms.platform.infrastructure.metrics.constants.ObjectPoolMetricConstants.*;

public class IndividualPoolMetrics extends PlatformMetrics<IndividualPoolMetrics> {

    private final static IndividualPoolMetrics.Factory factory = new IndividualPoolMetrics.Factory();

    private final static ObjectPool<IndividualPoolMetrics> entityPool =
            ObjectPool.create("individualPoolMetrics", "IndividualPoolMetrics", factory,
                    ObjectPool.PoolAttributes.create().setIsThreadSafe(true).setInitCapacity(8).setShouldPreAllocate(true));

    private final List<Metric> metricsCache = new ArrayList<>();

    private String poolName;
    private long puts;          // number of puts into the ObjectPool
    private long gets;          // number of gets from the ObjectPool
    private long hits;          // number of hits from ObjectPool
    private long misses;        // number of misses from ObjectPool
    private long growths;       // number of growths from ObjectPool
    private long evicts;        // number of evicts from ObjectPool
    private long dWashes;       // number of detached washes from ObjectPool
    private long capacity;     // total size of Pool
    private long size;         // current size of Pool
    private long preAllocated; // size with what the pool was pre-allocated with

    public static IndividualPoolMetrics create() {
        final var individualPoolMetrics = entityPool.get();
        individualPoolMetrics.setMetricsRecordingTime();
        return individualPoolMetrics;
    }

    @Override
    public IndividualPoolMetrics reset() {
        this.poolName = null;
        this.puts = 0L;
        this.gets = 0L;
        this.hits = 0L;
        this.misses = 0L;
        this.growths = 0L;
        this.evicts = 0L;
        this.dWashes = 0L;
        this.capacity = 0L;
        this.size = 0L;
        this.preAllocated = 0L;
        this.metricsCache.clear();
        setMetricsRecordingTime(0);
        return this;
    }

    // --- Getters and Setters ---

    public String getPoolName() { return poolName; }
    public void setPoolName(String poolName) { this.poolName = poolName; }

    public long getPuts() { return puts; }
    public void setPuts(long puts) { this.puts = puts; }

    public long getGets() { return gets; }
    public void setGets(long gets) { this.gets = gets; }

    public long getHits() { return hits; }
    public void setHits(long hits) { this.hits = hits; }

    public long getMisses() { return misses; }
    public void setMisses(long misses) { this.misses = misses; }

    public long getGrowths() { return growths; }
    public void setGrowths(long growths) { this.growths = growths; }

    public long getEvicts() { return evicts; }
    public void setEvicts(long evicts) { this.evicts = evicts; }

    public long getdWashes() { return dWashes; }
    public void setdWashes(long dWashes) { this.dWashes = dWashes; }

    /** @see #getdWashes() */
    public long getWashes() {
        return dWashes;
    }

    public long getCapacity() { return capacity; }
    public void setCapacity(long capacity) { this.capacity = capacity; }

    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }

    public long getPreAllocated() { return preAllocated; }
    public void setPreAllocated(long preAllocated) { this.preAllocated = preAllocated; }

    @Override
    public List<Metric> get(Metric.MetricBuilder metricBuilder) {
        final var metricsRecordingTimeUTC = getMetricsRecordingTimeUTC();

        Metric putMetric = metricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(OBJECT_POOL_LEAK_METRICS_GROUP)
                .withLabel(OBJECT_POOL_PUT_METRICS_LABEL)
                .withValue(getPuts())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withTag(getPoolName())
                .withUnit(NOT_SET).build();
        this.metricsCache.add(putMetric);

        Metric getMetric = metricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(OBJECT_POOL_LEAK_METRICS_GROUP)
                .withLabel(OBJECT_POOL_GET_METRICS_LABEL)
                .withValue(getGets())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withTag(getPoolName())
                .withUnit(NOT_SET).build();
        this.metricsCache.add(getMetric);

        Metric hitMetric = metricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(OBJECT_POOL_LEAK_METRICS_GROUP)
                .withLabel(OBJECT_POOL_HIT_METRICS_LABEL)
                .withValue(getHits())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withTag(getPoolName())
                .withUnit(NOT_SET).build();
        this.metricsCache.add(hitMetric);

        Metric missMetric = metricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(OBJECT_POOL_LEAK_METRICS_GROUP)
                .withLabel(OBJECT_POOL_MISS_METRICS_LABEL)
                .withValue(getMisses())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withTag(getPoolName())
                .withUnit(NOT_SET).build();
        this.metricsCache.add(missMetric);

        Metric growthMetric = metricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(OBJECT_POOL_LEAK_METRICS_GROUP)
                .withLabel(OBJECT_POOL_GROWTH_METRICS_LABEL)
                .withValue(getGrowths())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withTag(getPoolName())
                .withUnit(NOT_SET).build();
        this.metricsCache.add(growthMetric);

        Metric evictMetric = metricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(OBJECT_POOL_LEAK_METRICS_GROUP)
                .withLabel(OBJECT_POOL_EVICT_METRICS_LABEL)
                .withValue(getEvicts())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withTag(getPoolName())
                .withUnit(NOT_SET).build();
        this.metricsCache.add(evictMetric);

        Metric dWashMetric = metricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(OBJECT_POOL_LEAK_METRICS_GROUP)
                .withLabel(OBJECT_POOL_DWASH_METRICS_LABEL)
                .withValue(getdWashes())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withTag(getPoolName())
                .withUnit(NOT_SET).build();
        this.metricsCache.add(dWashMetric);

        Metric capacityMetric = metricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(OBJECT_POOL_LEAK_METRICS_GROUP)
                .withLabel(OBJECT_POOL_CAPACITY_METRICS_LABEL)
                .withValue(getCapacity())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withTag(getPoolName())
                .withUnit(NOT_SET).build();
        this.metricsCache.add(capacityMetric);

        Metric sizeMetric = metricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(OBJECT_POOL_LEAK_METRICS_GROUP)
                .withLabel(OBJECT_POOL_SIZE_METRICS_LABEL)
                .withValue(getSize())
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withTag(getPoolName())
                .withUnit(NOT_SET).build();
        this.metricsCache.add(sizeMetric);

        Metric preAllocatedMetric = metricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(OBJECT_POOL_LEAK_METRICS_GROUP)
                .withLabel(OBJECT_POOL_PREALLOCATE_METRICS_LABEL)
                .withValue(getGets()) // Note: Screenshot 8 shows getGets() being used for preAllocatedMetric
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withTag(getPoolName())
                .withUnit(NOT_SET).build();
        this.metricsCache.add(preAllocatedMetric);

        return this.metricsCache;
    }

    /**
     * Factory for creating Objects. If any class wants to use the pool they need to define factory
     * and implement methods.
     */
    private final static class Factory implements ObjectPool.ObjectFactory<IndividualPoolMetrics> {
        @Override
        public IndividualPoolMetrics createItem(final ObjectPool.Disposer<IndividualPoolMetrics> disposer) {
            return new IndividualPoolMetrics().initialize(disposer);
        }

        @Override
        public IndividualPoolMetrics[] createItemArray(int size) {
            return new IndividualPoolMetrics[size];
        }
    }
}
