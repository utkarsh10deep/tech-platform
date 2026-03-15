package com.flexiwms.platform.infrastructure.metrics;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.metrics.constants.APIMetricConstants;
import com.flexiwms.platform.infrastructure.metrics.constants.ObjectPoolMetricConstants;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.APICallMetrics;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.IndividualAppMetrics;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.IndividualDisruptorMetrics;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.IndividualGCMetrics;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.IndividualPoolMetrics;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.IndividualThreadMetrics;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.IndividualThroughputMetrics;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.MemoryMetrics;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.MetricsPacker;
import com.flexiwms.platform.infrastructure.tracing.TraceInfo;

import java.util.Date;
import java.util.List;

import static com.flexiwms.platform.infrastructure.utils.DateTimeUtil.nanoTimeToStr;

class MetricsDebugWriter {

    private static final StringBuilder sb = new StringBuilder();

    private static final long GB = 1024L * 1024L * 1024L;
    private static final long MB = 1024L * 1024L;
    private static final long KB = 1024L;

    private static final String LEFT_JUSTIFIED_FORMATTER = " %-10s %-10s %-20s";

    private MetricsDebugWriter() {
        throw new UnsupportedOperationException("Static member Utility class, can't be instantiated");
    }

    public static void writeDebugMetrics(final MetricsPacker metricsPacker) {

        printSystemStats(metricsPacker.getCollectionStartTimeMillis(), metricsPacker.getCollectionDurationNanos());
        printMemoryStats(metricsPacker.getMemoryMetrics());
        printGCStats(metricsPacker.getGcMetricsList());
        printThreadStats(metricsPacker.getThreadMetricsList());
        printApplicationStats(metricsPacker.getAppMetricsList());
        printPoolLeakStats(metricsPacker.getPoolMetricsList());
        printApiMetricsStats(metricsPacker.getApiCallMetricsList());
        printDisruptorStats(metricsPacker.getDisruptorMetricsList());
        printThroughputMetricStats(metricsPacker.getThroughputMetricsList());

        System.out.println(sb.toString());
        sb.delete(0, sb.length());
    }

    private static void printSystemStats(final long collectionTimeStart, final long collectionDuration) {

        sb.setLength(0);
        sb.append("\n");
        sb.append("[System Stats]").append("\n");

        sb.append(String.format(
                "%s %s (pid=%s) (hostname=%s) (IPAddress=%s) (collection time=%s)",
                new Date(collectionTimeStart),
                Settings.getInstance().getAppName(),
                Settings.getInstance().getProcessId(),
                Settings.getInstance().getHostName(),
                Settings.getInstance().getIPAddress(),
                nanoTimeToStr(collectionDuration)
        )).append("\n");
    }

    private static void printMemoryStats(final List<MemoryMetrics> stats) {

        sb.append("[Memory Stats]").append("\n");

        for (MemoryMetrics memoryMetrics : stats) {
            sb.append(String.format(
                    " HEAP %s init %s used %s commit %s max metrics recorded at %s",
                    memToStr(memoryMetrics.getInitMemory()),
                    memToStr(memoryMetrics.getUsedMemory()),
                    memToStr(memoryMetrics.getCommittedMemory()),
                    memToStr(memoryMetrics.getMaxMemory()),
                    memoryMetrics.getMetricsRecordingTimeUTC()
            )).append("\n");
        }
    }

    private static void printGCStats(final List<IndividualGCMetrics> individualGCMetricsList) {

        sb.append("[GC Stats]").append("\n");

        for (IndividualGCMetrics individualGCMetric : individualGCMetricsList) {
            sb.append(String.format(
                    " %-20s %d %sms metrics recorded at %s",
                    individualGCMetric.getCollectorName(),
                    individualGCMetric.getCollectionCount(),
                    individualGCMetric.getCollectionTime(),
                    individualGCMetric.getMetricsRecordingTimeUTC()
            )).append("\n");
        }
    }

    private static void printThreadStats(final List<IndividualThreadMetrics> individualThreadMetricsList) {

        sb.append("[Thread Stats]").append("\n");

        sb.append(String.format(
                " Threads: %d total (%d daemon) %d peak",
                individualThreadMetricsList.get(0).getThreadCount(),
                individualThreadMetricsList.get(0).getDaemonThreadCount(),
                individualThreadMetricsList.get(0).getPeakThreadCount()
        )).append("\n");

        sb.append(" [Individual Thread Stats]").append("\n");

        sb.append(String.format(
                " %-6s %-11s %-6s %-6s %-6s %-7s %-16s %-55s",
                "ID",
                "CPU",
                "CPU%",
                "USER%",
                "DCPU",
                "DCPU%",
                "STATE",
                "NAME"
        )).append("\n");

        for (IndividualThreadMetrics individualThreadMetric : individualThreadMetricsList) {
            sb.append(String.format(
                    " %-6d %-11s %-6d %-6d %-6s %-6d %-7d %-16s %-55s",
                    individualThreadMetric.getThreadId(),
                    nanoTimeToStr(individualThreadMetric.getCpuTime()),
                    individualThreadMetric.getCpuTimePct(),
                    individualThreadMetric.getUsrTimePct(),
                    nanoTimeToStr(individualThreadMetric.getCpuTimeDelta()),
                    individualThreadMetric.getCpuTimeDeltaPct(),
                    individualThreadMetric.getUsrTimeDeltaPct(),
                    individualThreadMetric.getThreadState(),
                    individualThreadMetric.getThreadName()
            )).append("\n");
        }
    }

    private static void printApplicationStats(final List<IndividualAppMetrics> individualAppMetricsList) {

        sb.append("[Application Stats]").append("\n");

        for (IndividualAppMetrics individualAppMetric : individualAppMetricsList) {

            String[] correlationIds = {
                    individualAppMetric.getCorrelationId(),
                    individualAppMetric.getSpanId()
            };

            sb.append(String.format(
                    "%s/%s/%s/%s/%d (metrics recorded at %s)",
                    String.join(",", correlationIds),
                    individualAppMetric.getLabel(),
                    individualAppMetric.getTag(),
                    individualAppMetric.getValue(),
                    individualAppMetric.getMetricsRecordingTimeUTC()
            )).append("\n");
        }
    }

    private static void printDisruptorStats(final List<IndividualDisruptorMetrics> individualDisruptorMetricsList) {

        sb.append("[Disruptor Stats]").append("\n");

        sb.append(String.format(
                " %-10s %-10s %-15s %-25s %-10s",
                "InitSize",
                "CurSize",
                "Consumers",
                "WaitStrategy",
                "Name"
        )).append("\n");

        for (IndividualDisruptorMetrics individualDisruptorMetric : individualDisruptorMetricsList) {

            sb.append(String.format(
                    " %-10s %-10s %-15s %-25s %-10s",
                    individualDisruptorMetric.getInitialSize(),
                    individualDisruptorMetric.getCurrentSize(),
                    individualDisruptorMetric.getNumOfConsumers(),
                    individualDisruptorMetric.getWaitStrategy(),
                    individualDisruptorMetric.getDisruptorName()
            )).append("\n");
        }
    }

    private static void printPoolLeakStats(final List<IndividualPoolMetrics> individualPoolMetricsList) {

        sb.append("[Pool Leak Stats]").append("\n");

        sb.append(String.format(
                " %-6s %-6s %-6s %-6s %-10s %-8s %-8s %-10s %-6s %-15s %-40s",
                ObjectPoolMetricConstants.OBJECT_POOL_PUT_METRICS_LABEL,
                ObjectPoolMetricConstants.OBJECT_POOL_GET_METRICS_LABEL,
                ObjectPoolMetricConstants.OBJECT_POOL_HIT_METRICS_LABEL,
                ObjectPoolMetricConstants.OBJECT_POOL_MISS_METRICS_LABEL,
                ObjectPoolMetricConstants.OBJECT_POOL_GROWTH_METRICS_LABEL,
                ObjectPoolMetricConstants.OBJECT_POOL_EVICT_METRICS_LABEL,
                ObjectPoolMetricConstants.OBJECT_POOL_WASH_METRICS_LABEL,
                ObjectPoolMetricConstants.OBJECT_POOL_CAPACITY_METRICS_LABEL,
                ObjectPoolMetricConstants.OBJECT_POOL_SIZE_METRICS_LABEL,
                ObjectPoolMetricConstants.OBJECT_POOL_PREALLOCATE_METRICS_LABEL,
                "NAME"
        )).append("\n");

        for (IndividualPoolMetrics individualPoolMetric : individualPoolMetricsList) {

            sb.append(String.format(
                    " %-6d %-6d %-6d %-6d %-10d %-8d %-8d %-10d %-6d %-15d %-40s",
                    individualPoolMetric.getPuts(),
                    individualPoolMetric.getGets(),
                    individualPoolMetric.getHits(),
                    individualPoolMetric.getMisses(),
                    individualPoolMetric.getGrowths(),
                    individualPoolMetric.getEvicts(),
                    individualPoolMetric.getWashes(),
                    individualPoolMetric.getCapacity(),
                    individualPoolMetric.getSize(),
                    individualPoolMetric.getPreAllocated(),
                    individualPoolMetric.getPoolName()
            )).append("\n");
        }
    }

    private static void printThroughputMetricStats(final List<IndividualThroughputMetrics> individualThroughputMetricsList) {

        sb.append("[Throughput Metrics]").append("\n");

        sb.append(String.format(
                LEFT_JUSTIFIED_FORMATTER,
                "Throughput",
                "Type",
                "Pipeline"
        )).append("\n");

        for (IndividualThroughputMetrics individualThroughputMetric : individualThroughputMetricsList) {

            sb.append(String.format(
                    LEFT_JUSTIFIED_FORMATTER,
                    individualThroughputMetric.getThroughputNumberDecode(),
                    "DECODE",
                    individualThroughputMetric.getPipelineName()
            )).append("\n");

            sb.append(String.format(
                    LEFT_JUSTIFIED_FORMATTER,
                    individualThroughputMetric.getThroughputNumberWrite(),
                    "WRITE",
                    individualThroughputMetric.getPipelineName()
            )).append("\n");
        }
    }

    private static void printApiMetricsStats(final List<APICallMetrics> individualAPICallMetricsList) {

        sb.append("[API Metrics]").append("\n");

        sb.append(String.format(
                " EndPoint \t\t\t%-10s %-6s %-6s %-30s %6s",
                APIMetricConstants.API_METRICS_HTTP_METHOD_LABEL,
                APIMetricConstants.API_METRICS_RESPONSE_STATUS_LABEL,
                APIMetricConstants.API_METRICS_LATENCY_LABEL,
                "MetricsRecorded",
                "TracingInfo"
        )).append("\n");

        individualAPICallMetricsList.forEach(apiMetric ->
                sb.append(String.format(
                        " %-24s %-10s %-14s %-6s %-30s %s",
                        apiMetric.getEndPoint(),
                        apiMetric.getHttpMethod(),
                        apiMetric.getHttpStatus(),
                        nanoTimeToStr(apiMetric.getTotalTime()),
                        apiMetric.getMetricsRecordingTimeUTC(),
                        getTracingInfo(apiMetric.getTraceInfo())
                )).append("\n")
        );
    }

    private static String getTracingInfo(TraceInfo traceInfo) {

        StringBuilder sb = new StringBuilder("{traceId=");

        if (traceInfo.getTraceId() != null) {
            sb.append(traceInfo.getTraceId());
        }

        sb.append(", spanId=");

        if (traceInfo.getSpanId() != null) {
            sb.append(traceInfo.getSpanId());
        }

        sb.append(", parentId=");

        if (traceInfo.getParentId() != null) {
            sb.append(traceInfo.getParentId());
        }

        sb.append("}");

        return sb.toString();
    }

    private static String memToStr(final long val) {

        if (val >= GB) {
            return String.format("%.1f", (float) val / GB) + "G";
        } else if (val >= MB) {
            return String.format("%d", val / MB) + "M";
        } else {
            return String.format("%d", val / KB) + "K";
        }
    }
}
