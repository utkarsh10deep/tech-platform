package com.flexiwms.platform.infrastructure.metrics.constants;

public class ThroughputMetricsConstants {

    public static final String THROUGHPUT_METRICS_GROUP = "throughputMetrics";

    public static final String WRITE_THROUGHPUT_LABEL = "writeThroughput";

    public static final String DECODE_THROUGHPUT_LABEL = "decodeThroughput";

    private ThroughputMetricsConstants() {
        throw new UnsupportedOperationException(
                "Static member Utility class, can't be instantiated"
        );
    }
}
