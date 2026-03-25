package com.flexiwms.platform.infrastructure.metrics.metricsBeans;

import com.flexiwms.platform.infrastructure.metrics.common.Metric;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import java.util.ArrayList;
import java.util.List;

import static com.google.common.base.Preconditions.checkNotNull;

import static com.flexiwms.platform.infrastructure.metrics.common.Category.GAUGE;
import static com.flexiwms.platform.infrastructure.metrics.common.Units.Default.NOT_SET;
import static com.flexiwms.platform.infrastructure.metrics.constants.ThreadMetricConstants.*;

public class IndividualThreadMetrics extends PlatformMetrics<IndividualThreadMetrics> implements Comparable<IndividualThreadMetrics> {

    private static final IndividualThreadMetrics.Factory factory = new IndividualThreadMetrics.Factory();

    private static final ObjectPool<IndividualThreadMetrics> entityPool =
            ObjectPool.create("individualThreadMetrics", "IndividualThreadMetrics", factory,
                    ObjectPool.PoolAttributes.create().setIsThreadSafe(true).setInitCapacity(16).setShouldPreAllocate(true));

    private final List<Metric> metricsCache = new ArrayList<>();

    private int threadCount;
    private int daemonThreadCount;
    private int peakThreadCount;
    private String threadName;
    private String threadState;
    private long threadId;
    private long cpuTime;
    private long cpuTimePct;
    private long usrTimePct;
    private long cpuTimeDelta;
    private long cpuTimeDeltaPct;
    private long usrTimeDelta;
    private long usrTimeDeltaPct;

    public static IndividualThreadMetrics create() {
        final var individualThreadMetrics = entityPool.get();
        individualThreadMetrics.setMetricsRecordingTime();
        return individualThreadMetrics;
    }

    @Override
    public IndividualThreadMetrics reset() {
        this.threadCount = 0;
        this.daemonThreadCount = 0;
        this.peakThreadCount = 0;
        this.threadId = 0L;
        this.cpuTime = 0L;
        this.cpuTimePct = 0L;
        this.usrTimePct = 0L;
        this.cpuTimeDelta = 0L;
        this.cpuTimeDeltaPct = 0L;
        this.usrTimeDelta = 0L;
        this.usrTimeDeltaPct = 0L;
        this.threadName = "";
        this.threadState = "";
        this.metricsCache.clear();
        setMetricsRecordingTime(0);
        return this;
    }

    // --- Getters and Setters ---

    public String getThreadName() { return threadName; }
    public void setThreadName(String threadName) { this.threadName = threadName; }

    public String getThreadState() { return threadState; }
    public void setThreadState(String threadState) { this.threadState = threadState; }

    public long getThreadId() { return threadId; }
    public void setThreadId(long threadId) { this.threadId = threadId; }

    public long getCpuTimePct() { return cpuTimePct; }
    public void setCpuTimePct(long cpuTimePct) { this.cpuTimePct = cpuTimePct; }

    public long getUsrTimePct() { return usrTimePct; }
    public void setUsrTimePct(long usrTimePct) { this.usrTimePct = usrTimePct; }

    public long getCpuTime() { return cpuTime; }
    public void setCpuTime(long cpuTime) { this.cpuTime = cpuTime; }

    public long getCpuTimeDelta() { return cpuTimeDelta; }
    public void setCpuTimeDelta(long cpuTimeDelta) { this.cpuTimeDelta = cpuTimeDelta; }

    public long getCpuTimeDeltaPct() { return cpuTimeDeltaPct; }
    public void setCpuTimeDeltaPct(long cpuTimeDeltaPct) { this.cpuTimeDeltaPct = cpuTimeDeltaPct; }

    public long getUsrTimeDelta() { return usrTimeDelta; }
    public void setUsrTimeDelta(long usrTimeDelta) { this.usrTimeDelta = usrTimeDelta; }

    public long getUsrTimeDeltaPct() { return usrTimeDeltaPct; }
    public void setUsrTimeDeltaPct(long usrTimeDeltaPct) { this.usrTimeDeltaPct = usrTimeDeltaPct; }

    public int getThreadCount() { return threadCount; }
    public void setThreadCount(int threadCount) { this.threadCount = threadCount; }

    public int getDaemonThreadCount() { return daemonThreadCount; }
    public void setDaemonThreadCount(int daemonThreadCount) { this.daemonThreadCount = daemonThreadCount; }

    public int getPeakThreadCount() { return peakThreadCount; }
    public void setPeakThreadCount(int peakThreadCount) { this.peakThreadCount = peakThreadCount; }

    @Override
    public List<Metric> get(Metric.MetricBuilder metricBuilder) {
        final var metricsRecordingTimeUTC = getMetricsRecordingTimeUTC();

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THREAD_METRICS_GROUP)
                .withLabel(THREAD_COUNT_LABEL)
                .withValue(threadCount)
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THREAD_METRICS_GROUP)
                .withLabel(DAEMON_THREAD_COUNT_LABEL)
                .withValue(daemonThreadCount)
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THREAD_METRICS_GROUP)
                .withLabel(PEAK_THREAD_COUNT_LABEL)
                .withValue(peakThreadCount)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THREAD_METRICS_GROUP)
                .withLabel(CPU_TIME_LABEL)
                .withValue(getCpuTime())
                .withTag(threadName)
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THREAD_METRICS_GROUP)
                .withLabel(CPU_TIME_PCT_LABEL)
                .withValue(getCpuTimePct())
                .withTag(threadName)
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THREAD_METRICS_GROUP)
                .withLabel(CPU_TIME_DELTA_LABEL)
                .withValue(getCpuTimeDelta())
                .withTag(threadName)
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THREAD_METRICS_GROUP)
                .withLabel(CPU_TIME_DELTA_PCT_LABEL)
                .withValue(getCpuTimeDeltaPct())
                .withTag(threadName)
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THREAD_METRICS_GROUP)
                .withLabel(USR_TIME_PCT_LABEL)
                .withValue(getUsrTimePct())
                .withTag(threadName)
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THREAD_METRICS_GROUP)
                .withLabel(USR_TIME_DELTA_LABEL)
                .withValue(getUsrTimeDelta())
                .withTag(threadName)
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THREAD_METRICS_GROUP)
                .withLabel(USR_TIME_DELTA_PCT_LABEL)
                .withValue(getUsrTimeDeltaPct())
                .withTag(threadName)
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        this.metricsCache.add(metricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(THREAD_METRICS_GROUP)
                .withLabel(THREAD_STATE_LABEL)
                .withValue(Thread.State.valueOf(getThreadState()).ordinal())
                .withTag(threadName)
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .withUnit(NOT_SET).build());

        return this.metricsCache;
    }

    @Override
    public int compareTo(IndividualThreadMetrics individualThreadMetric) {
        checkNotNull(individualThreadMetric, "Supplied thread metrics cannot be null");
        return (int) (cpuTime - individualThreadMetric.cpuTime);
    }

    /**
     * Factory for creating Objects.
     */
    private static final class Factory implements ObjectPool.ObjectFactory<IndividualThreadMetrics> {
        @Override
        public IndividualThreadMetrics createItem(final ObjectPool.Disposer<IndividualThreadMetrics> disposer) {
            return new IndividualThreadMetrics().initialize(disposer);
        }

        @Override
        public IndividualThreadMetrics[] createItemArray(int size) {
            return new IndividualThreadMetrics[size];
        }
    }
}
