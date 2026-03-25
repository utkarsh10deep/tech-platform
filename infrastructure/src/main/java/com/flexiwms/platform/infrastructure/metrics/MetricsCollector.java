package com.flexiwms.platform.infrastructure.metrics;

import com.flexiwms.platform.infrastructure.metrics.metricsBeans.*;
import com.flexiwms.platform.infrastructure.metrics.common.Metric;
import com.flexiwms.platform.infrastructure.metrics.common.Metric.MetricBuilder;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.operation.OperationConstants;
import com.flexiwms.platform.infrastructure.utils.DisruptorRegistry;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.utils.ObjectWasher;
import com.google.common.collect.Sets;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.management.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public class MetricsCollector extends Thread {

    public static final String METRICS_BOOKMARK = "Metrics-Bookmark";
    private static final MetricsCollector instance = new MetricsCollector();
    private static final String METRICS_COLLECTOR_WRITER = "MetricsCollector-Writer";

    private final Logger logger = LogManager.getLogger(MetricsCollector.class);

    private final ThreadMXBean threadBean;
    private final MemoryMXBean memoryBean;
    private final AppInformation appInformation;

    private final LinkedBlockingQueue<IndividualAppMetrics> linkedBlockingQueue;
    private final LinkedBlockingQueue<APICallMetrics> linkedBlockingAPICallQueue;

    private final MetricsPacker metricsPacker;
    private final HashMap<Long, ThreadStats> threadsStats;
    private final TreeMap<Long, IndividualThreadMetrics> sortedThreadStats;

    private final boolean collectMetrics;
    private final boolean collectAppMetrics;
    private final long metricsCollectionDuration;

    private final List<IndividualGCMetrics> individualGCMetricsList;
    private final List<IndividualAppMetrics> individualAppMetricsList;
    private final List<IndividualPoolMetrics> individualPoolMetricsList;
    private final List<IndividualDisruptorMetrics> individualDisruptorMetricsList;
    private final List<APICallMetrics> individualAPICallMetricsList;
    private final List<IndividualThroughputMetrics> individualThroughputMetricsList;
    private final List<MemoryMetrics> memoryMetricsList;

    private final ConcurrentHashMap<String, AtomicLong> throughputMetricsCacheWrite;
    private final ConcurrentHashMap<String, AtomicLong> throughputMetricsCacheDecode;
    private final boolean printMetricsOnConsole;

    private MetricsCollector() {
        setDaemon(true);
        setName(METRICS_COLLECTOR_WRITER);

        this.collectMetrics = Settings.getInstance().getMetricsConfig().isMetricsEnabled();
        this.collectAppMetrics = Settings.getInstance().getMetricsConfig().isMetricsEnabled();
        this.metricsCollectionDuration = Settings.getInstance().getMetricsConfig().getMetricsCollectionDurationInMs();

        this.threadBean = ManagementFactory.getThreadMXBean();
        this.memoryBean = ManagementFactory.getMemoryMXBean();

        this.appInformation = AppInformation.get();
        this.linkedBlockingQueue = new LinkedBlockingQueue<>();
        this.linkedBlockingAPICallQueue = new LinkedBlockingQueue<>();
        this.metricsPacker = new MetricsPacker();
        this.printMetricsOnConsole = Settings.getInstance().getMetricsConfig().isPrintMetricsOnConsole();
        this.threadsStats = new HashMap<>();
        this.sortedThreadStats = new TreeMap<>(Comparator.reverseOrder());

        this.throughputMetricsCacheWrite = new ConcurrentHashMap<>(8);
        this.throughputMetricsCacheDecode = new ConcurrentHashMap<>(8);

        this.individualGCMetricsList = new ArrayList<>();
        this.individualAppMetricsList = new ArrayList<>();
        this.individualPoolMetricsList = new ArrayList<>();
        this.individualDisruptorMetricsList = new ArrayList<>();
        this.individualAPICallMetricsList = new ArrayList<>();
        this.individualThroughputMetricsList = new ArrayList<>();
        this.memoryMetricsList = new ArrayList<>();
    }

    public static MetricsCollector getInstance() { return instance; }

    @Override
    public final void run() {
        while (collectMetrics) {
            try {
                Thread.sleep(this.metricsCollectionDuration);
                logger.trace("Collecting metrics");
                cleanUp();

                long wallTime = System.currentTimeMillis();
                long startCollectionNano = System.nanoTime();

                this.metricsPacker.setCollectionStartTimeMillis(wallTime);
                this.metricsPacker.setMemoryMetrics(gatherMemoryMetrics());
                this.metricsPacker.setThreadMetricsList(gatherThreadMetrics());
                this.metricsPacker.setGcMetricsList(gatherGCMetrics());
                this.metricsPacker.setAppMetricsList(gatherAppMetrics());
                this.metricsPacker.setAppInformation(appInformation);
                this.metricsPacker.setPoolMetricsList(gatherPoolMetrics());
                this.metricsPacker.setDisruptorMetricsList(gatherDisruptorMetrics());
                this.metricsPacker.setApiCallMetricsList(gatherAPIMetrics());
                this.metricsPacker.setThroughputMetricsList(gatherThroughputMetrics());
                this.metricsPacker.setCollectionDurationNanos(System.nanoTime() - startCollectionNano);

                if (!printMetricsOnConsole) {
                    MetricsPublisher
                            .publish(this.metricsPacker.getMetrics())
                            .whenComplete((result, ex) -> {
                                if (ex instanceof NonTransientException) {
                                    logger.error("Metrics collector has been configured to collect metrics but the sink is not or incorrectly configured.");
                                }
                            });
                } else {
                    MetricsDebugWriter.writeDebugMetrics(this.metricsPacker);
                }

            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                logger.error("MetricsCollector Thread Exception: {} ", () -> exception.toString(), () -> exception);
            }
        }
    }

    private List<MemoryMetrics> gatherMemoryMetrics() {
        final MemoryUsage beanHeapUsage = memoryBean.getHeapMemoryUsage();

        MemoryMetrics memoryMetrics = MemoryMetrics.create();
        memoryMetrics.setInitMemory(beanHeapUsage.getInit());
        memoryMetrics.setCommittedMemory(beanHeapUsage.getCommitted());
        memoryMetrics.setUsedMemory(beanHeapUsage.getUsed());
        memoryMetrics.setMaxMemory(beanHeapUsage.getMax());

        this.memoryMetricsList.add(memoryMetrics);

        return this.memoryMetricsList;
    }

    private List<IndividualThreadMetrics> gatherThreadMetrics() {
        final long[] ids = threadBean.getAllThreadIds();
        long totalCpuTime = 0;
        long totalDeltaCpuTime = 0;
        for (int i = 0; i < ids.length; i++) {
            ThreadStats threadStatsLocal = threadsStats.get(ids[i]);
            if (threadStatsLocal == null) {
                final ThreadInfo threadInfo = threadBean.getThreadInfo(ids[i]);
                if (threadInfo == null) {
                    continue;
                }
                threadStatsLocal = new ThreadStats(ids[i]);
                threadsStats.put(ids[i], threadStatsLocal);
            }
            threadStatsLocal.stamp();
            totalCpuTime += threadStatsLocal.cpuTimeCurrent;
            totalDeltaCpuTime += (threadStatsLocal.cpuTimeCurrent - threadStatsLocal.cpuTimeLast);
        }
        setSortedThreadStats(totalCpuTime, totalDeltaCpuTime);

        return this.sortedThreadStats.values().stream()
                .limit(Settings.getInstance().getMetricsConfig().getThreadsStatsToPrint()).toList();
    }

    private void setSortedThreadStats(long totalCpuTime, long totalDeltaCpuTime) {
        for (ThreadStats threadStats : threadsStats.values()) {
            final long cpuTimePct = totalCpuTime > 0 ? (long) Math.ceil(((double) threadStats.cpuTimeCurrent * 100) / totalCpuTime) : 0;
            final long usrTimePct = threadStats.cpuTimeCurrent > 0 ? (long) Math.ceil(((double) threadStats.usrTimeCurrent * 100) / threadStats.cpuTimeCurrent) : 0;
            final long cpuTimeDelta = threadStats.cpuTimeCurrent - threadStats.cpuTimeLast;
            final long cpuTimeDeltaPct = totalDeltaCpuTime > 0 ? (long) Math.ceil(((double) cpuTimeDelta * 100) / totalDeltaCpuTime) : 0;
            final long usrTimeDelta = threadStats.usrTimeCurrent - threadStats.usrTimeLast;
            final long usrTimeDeltaPct = cpuTimeDelta > 0 ? (long) Math.ceil(((double) usrTimeDelta * 100) / cpuTimeDelta) : 0;

            final ThreadInfo threadInfo = threadBean.getThreadInfo(threadStats.id);
            if (threadInfo != null) {
                IndividualThreadMetrics individualThreadMetrics = IndividualThreadMetrics.create();
                individualThreadMetrics.setThreadCount(this.threadBean.getThreadCount());
                individualThreadMetrics.setDaemonThreadCount(this.threadBean.getDaemonThreadCount());
                individualThreadMetrics.setPeakThreadCount(this.threadBean.getPeakThreadCount());
                individualThreadMetrics.setThreadId(threadInfo.getThreadId());
                individualThreadMetrics.setThreadName(threadInfo.getThreadName());
                individualThreadMetrics.setThreadState(threadInfo.getThreadState().toString());
                individualThreadMetrics.setCpuTime(threadStats.cpuTimeCurrent);
                individualThreadMetrics.setCpuTimePct(cpuTimePct);
                individualThreadMetrics.setCpuTimeDelta(cpuTimeDelta);
                individualThreadMetrics.setCpuTimeDeltaPct(cpuTimeDeltaPct);
                individualThreadMetrics.setUsrTimePct(usrTimePct);
                individualThreadMetrics.setUsrTimeDelta(usrTimeDelta);
                individualThreadMetrics.setUsrTimeDeltaPct(usrTimeDeltaPct);
                this.sortedThreadStats.put(individualThreadMetrics.getCpuTime(), individualThreadMetrics);
            }
        }
    }

    private List<IndividualGCMetrics> gatherGCMetrics() {
        final List<GarbageCollectorMXBean> gcBeans = ManagementFactory.getGarbageCollectorMXBeans();
        for (int i = 0; i < gcBeans.size(); i++) {
            final GarbageCollectorMXBean gcBean = gcBeans.get(i);
            if (gcBean == null) {
                continue;
            }

            IndividualGCMetrics individualGCMetrics = IndividualGCMetrics.create();
            individualGCMetrics.setCollectorName(gcBean.getName());
            individualGCMetrics.setCollectionCount(gcBean.getCollectionCount());
            individualGCMetrics.setCollectionTime(gcBean.getCollectionTime());
            this.individualGCMetricsList.add(individualGCMetrics);
        }
        return this.individualGCMetricsList;
    }

    public final void recordAppMetrics(IndividualAppMetrics metricsItem) {
        if (!this.collectAppMetrics) {
            return;
        }

        if (!this.linkedBlockingQueue.offer(metricsItem)) {
            logger.error("MetricsCollector queue for AppMetrics is full. Group: {}, Category: {}, Label: {} ", metricsItem.getGroup(), metricsItem.getCategory(), metricsItem.getLabel());
        }

        switch (metricsItem.getLabel()) {
            case OperationConstants.WRITER_ELAPSED_TIME:
                incrementThroughputNumbersWrite(metricsItem);
                break;
            case OperationConstants.DECODE_ELAPSED_TIME:
                incrementThroughputNumbersDecode(metricsItem);
                break;
            default:
                break;
        }
    }

    private void incrementThroughputNumbersWrite(IndividualAppMetrics metricsItem) {
        AtomicLong cacheNewValue = new AtomicLong(1);
        AtomicLong cacheCurrentValue;

        if ((cacheCurrentValue = this.throughputMetricsCacheWrite.putIfAbsent(metricsItem.getTag(), cacheNewValue)) != null) {
            cacheCurrentValue.incrementAndGet();
        }
    }

    private void incrementThroughputNumbersDecode(IndividualAppMetrics metricsItem) {
        AtomicLong cacheNewValue = new AtomicLong(1);
        AtomicLong cacheCurrentValue;

        if ((cacheCurrentValue = this.throughputMetricsCacheDecode.putIfAbsent(metricsItem.getTag(), cacheNewValue)) != null) {
            cacheCurrentValue.incrementAndGet();
        }
    }

    private List<IndividualThroughputMetrics> gatherThroughputMetrics() {
        for (String entry : Sets.union(this.throughputMetricsCacheWrite.keySet(), this.throughputMetricsCacheDecode.keySet())) {
            IndividualThroughputMetrics individualThroughputMetrics = IndividualThroughputMetrics.create();
            individualThroughputMetrics.setPipelineName(entry);
            individualThroughputMetrics.setThroughputNumberWrite(this.throughputMetricsCacheWrite.getOrDefault(entry, new AtomicLong(0)).getAndSet(0));
            individualThroughputMetrics.setThroughputNumberDecode(this.throughputMetricsCacheDecode.getOrDefault(entry, new AtomicLong(0)).getAndSet(0));
            this.individualThroughputMetricsList.add(individualThroughputMetrics);
        }
        return this.individualThroughputMetricsList;
    }

    public final void recordAPIMetrics(APICallMetrics apiCallMetrics) {
        if (!this.collectAppMetrics) {
            return;
        }

        if (!this.linkedBlockingAPICallQueue.offer(apiCallMetrics)) {
            logger.error("MetricsCollector queue for ApiMetrics is full. APICallMetrics: {}", apiCallMetrics);
        }
    }

    private List<IndividualPoolMetrics> gatherPoolMetrics() {
        ObjectWasher.getInstance().returnPoolMetrics(this.individualPoolMetricsList);
        return this.individualPoolMetricsList;
    }

    private List<IndividualDisruptorMetrics> gatherDisruptorMetrics() {
        DisruptorRegistry.getInstance().gatherDisruptorMetrics(this.individualDisruptorMetricsList);
        return this.individualDisruptorMetricsList;
    }

    private List<IndividualAppMetrics> gatherAppMetrics() {
        if (this.linkedBlockingQueue.peek() != null) {
            this.linkedBlockingQueue.drainTo(this.individualAppMetricsList);
        }
        return this.individualAppMetricsList;
    }

    private List<APICallMetrics> gatherAPIMetrics() {
        if (this.linkedBlockingAPICallQueue.peek() != null) {
            this.linkedBlockingAPICallQueue.drainTo(this.individualAPICallMetricsList);
        }
        return this.individualAPICallMetricsList;
    }

    private void cleanUp() {
        this.memoryMetricsList.forEach(PlatformMetrics::dispose);
        this.memoryMetricsList.clear();

        this.individualGCMetricsList.forEach(PlatformMetrics::dispose);
        this.individualGCMetricsList.clear();

        this.individualAppMetricsList.forEach(PlatformMetrics::dispose);
        this.individualAppMetricsList.clear();

        this.individualPoolMetricsList.forEach(PlatformMetrics::dispose);
        this.individualPoolMetricsList.clear();

        this.individualDisruptorMetricsList.forEach(PlatformMetrics::dispose);
        this.individualDisruptorMetricsList.clear();

        this.individualAPICallMetricsList.forEach(PlatformMetrics::dispose);
        this.individualAPICallMetricsList.clear();

        this.individualThroughputMetricsList.forEach(PlatformMetrics::dispose);
        this.individualThroughputMetricsList.clear();

        this.sortedThreadStats.values().forEach(PlatformMetrics::dispose);
        this.sortedThreadStats.clear();
    }

    private static class ThreadStats {
        private final long id;
        private long cpuTimeLast;
        private long cpuTimeCurrent;
        private long usrTimeLast;
        private long usrTimeCurrent;

        private ThreadStats(long id) {
            this.id = id;
            final ThreadMXBean bean = ManagementFactory.getThreadMXBean();
            this.cpuTimeCurrent = bean.getThreadCpuTime(id);
            this.usrTimeCurrent = bean.getThreadUserTime(id);
        }

        private void stamp() {
            final ThreadMXBean bean = ManagementFactory.getThreadMXBean();
            this.cpuTimeLast = this.cpuTimeCurrent;
            this.usrTimeLast = this.usrTimeCurrent;
            this.cpuTimeCurrent = bean.getThreadCpuTime(id);
            this.usrTimeCurrent = bean.getThreadUserTime(id);
        }
    }
}
