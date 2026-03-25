package com.flexiwms.platform.infrastructure.metrics.metricsBeans;

import com.flexiwms.platform.infrastructure.metrics.common.Metric;
import com.flexiwms.platform.infrastructure.metrics.common.Units;
import com.flexiwms.platform.infrastructure.resources.http.HttpMethod;
import com.flexiwms.platform.infrastructure.tracing.TraceInfo;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import java.util.ArrayList;
import java.util.List;

import static com.flexiwms.platform.infrastructure.metrics.common.Category.GAUGE;
import static com.flexiwms.platform.infrastructure.metrics.common.Category.LATENCY;
import static com.flexiwms.platform.infrastructure.metrics.constants.APIMetricConstants.API_METRICS_RESPONSE_STATUS_LABEL;
import static com.flexiwms.platform.infrastructure.metrics.constants.APIMetricConstants.API_METRICS_GROUP;
import static com.flexiwms.platform.infrastructure.metrics.constants.APIMetricConstants.API_METRICS_LATENCY_LABEL;
import static com.flexiwms.platform.infrastructure.metrics.constants.APIMetricConstants.API_METRICS_HTTP_METHOD_LABEL;

/**
 * Class APICallMetrics holds API Call information and implements MetricsInterface to get API Calls
 * Metrics information.
 */
public class APICallMetrics extends PlatformMetrics<APICallMetrics> {

    public static final int INIT_CAPACITY = 8;

    private static final APICallMetrics.Factory factory = new APICallMetrics.Factory();

    private static final ObjectPool<APICallMetrics> entityPool =
            ObjectPool.create("apiCallMetrics", "APICallMetrics", factory,
                    ObjectPool.PoolAttributes.create()
                            .setIsThreadSafe(true)
                            .setInitCapacity(INIT_CAPACITY)
                            .setShouldPreAllocate(true));

    private final StringBuilder sb = new StringBuilder();
    private final List<Metric> metricsCache = new ArrayList<>();

    private TraceInfo traceInfo;
    private HttpMethod httpMethod;
    private int httpStatus;
    private String apiReceivedTime;
    private long totalTime;
    private String endPoint;

    public static APICallMetrics create() {
        final var apiCallMetrics = entityPool.get();
        apiCallMetrics.setMetricsRecordingTime();
        return apiCallMetrics;
    }

    @Override
    public APICallMetrics reset() {
        this.sb.delete(0, sb.length());
        this.totalTime = 0L;
        this.apiReceivedTime = "";
        this.traceInfo = null;
        this.httpMethod = HttpMethod.NOT_DEFINED;
        this.httpStatus = 0;
        this.endPoint = "";
        this.metricsCache.clear();
        setMetricsRecordingTime(0);
        return this;
    }

    public TraceInfo getTraceInfo() {
        return traceInfo;
    }

    public void setTraceInfo(TraceInfo traceInfo) {
        this.traceInfo = traceInfo;
    }

    public HttpMethod getHttpMethod() {
        return httpMethod;
    }

    public void setHttpMethod(HttpMethod httpMethod) {
        this.httpMethod = httpMethod;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public void setHttpStatus(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    public long getTotalTime() {
        return totalTime;
    }

    public void setTotalTime(long totalTimeNano) {
        this.totalTime = totalTimeNano;
    }

    public String getEndPoint() {
        return endPoint;
    }

    public void setEndPoint(String endPoint) {
        this.endPoint = endPoint;
    }

    public String getApiReceivedTime() {
        return apiReceivedTime;
    }

    public void setApiReceivedTime(String apiReceivedTime) {
        this.apiReceivedTime = apiReceivedTime;
    }

    @Override
    public String toString() {
        sb.append("APIMetrics{");
        sb.append("traceInfo=").append(traceInfo);
        sb.append(", httpMethod=").append(httpMethod);
        sb.append(", httpStatus=").append(httpStatus);
        sb.append(", totalTime=").append(totalTime);
        sb.append(", receivedTime=").append(apiReceivedTime);
        sb.append(", endPoint=").append(endPoint).append('\'');
        sb.append('}');
        return sb.toString();
    }

    @Override
    public List<Metric> get(Metric.MetricBuilder metricBuilder) {
        metricBuilder.withMetricsRecordingTime(getMetricsRecordingTimeUTC());

        // Latency Metric
        final var timeMetrics = getResponseMetrics(metricBuilder);
        this.metricsCache.add(timeMetrics);

        // http method (GET, POST .....) Metric
        final var httpMethodMetrics = getHttpMethodMetrics(metricBuilder);
        this.metricsCache.add(httpMethodMetrics);

        // http status
        final var httpStatusMetrics = getHttpStatusMetrics(metricBuilder);
        this.metricsCache.add(httpStatusMetrics);

        return this.metricsCache;
    }

    private Metric getHttpStatusMetrics(Metric.MetricBuilder metricBuilder) {
        return Metric.MetricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(API_METRICS_GROUP)
                .withLabel(API_METRICS_RESPONSE_STATUS_LABEL)
                .withValue(httpStatus)
                .withTag(endPoint)
                .withCorrelationId(traceInfo.getTraceId())
                .withSpanId(traceInfo.getSpanId())
                .withParentId(traceInfo.getParentId())
                .build();
    }

    private Metric getHttpMethodMetrics(Metric.MetricBuilder metricBuilder) {
        return Metric.MetricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(GAUGE)
                .withGroup(API_METRICS_GROUP)
                .withLabel(API_METRICS_HTTP_METHOD_LABEL)
                .withValue(httpMethod.ordinal())
                .withTag(endPoint)
                .withCorrelationId(traceInfo.getTraceId())
                .withSpanId(traceInfo.getSpanId())
                .withParentId(traceInfo.getParentId())
                .build();
    }

    private Metric getResponseMetrics(Metric.MetricBuilder metricBuilder) {
        return Metric.MetricBuilder.aMetric().withPartialBuilder(metricBuilder)
                .withCategory(LATENCY)
                .withGroup(API_METRICS_GROUP)
                .withLabel(API_METRICS_LATENCY_LABEL)
                .withValue(totalTime / 1000)
                .withTag(endPoint)
                .withUnit(Units.TimeUnit.MICROSECONDS)
                .withCorrelationId(traceInfo.getTraceId())
                .withSpanId(traceInfo.getSpanId())
                .withParentId(traceInfo.getParentId())
                .build();
    }

    /**
     * Factory for creating Objects. If any class wants to use the pool they need to define factory
     * and implement methods.
     */
    private static final class Factory implements ObjectPool.ObjectFactory<APICallMetrics> {

        @Override
        public APICallMetrics createItem(final ObjectPool.Disposer<APICallMetrics> disposer) {
            return new APICallMetrics().initialize(disposer);
        }

        @Override
        public APICallMetrics[] createItemArray(int size) {
            return new APICallMetrics[size];
        }
    }
}

