package com.flexiwms.platform.infrastructure.metrics.constants;

/**
 * Interface to hold APIMetrics Constants
 */
public class APIMetricConstants {

    public static final String API_METRICS_GROUP = "PlatformAPI";

    public static final String API_METRICS_LATENCY_LABEL = "Total";

    public static final String API_METRICS_RECEIVED_TIME_LABEL = "Received";

    public static final String API_METRICS_HTTP_METHOD_LABEL = "HttpMethod";

    public static final String API_METRICS_RESPONSE_STATUS_LABEL = "ResponseStatus";

    private APIMetricConstants() {
        throw new UnsupportedOperationException(
                "Static member Utility class, can't be instantiated"
        );
    }
}

