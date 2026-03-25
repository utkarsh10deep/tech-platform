package com.flexiwms.platform.infrastructure.metrics.constants;

public final class ThroughputMetricConstants {

    public static final String THROUGHPUT_METRICS_GROUP = "Throughput";

    public static final String THROUGHPUT_COUNT_LABEL = "count";
    public static final String THROUGHPUT_MEAN_RATE_LABEL = "meanRate";
    public static final String THROUGHPUT_ONE_MINUTE_RATE_LABEL = "oneMinuteRate";
    public static final String THROUGHPUT_FIVE_MINUTE_RATE_LABEL = "fiveMinuteRate";
    public static final String THROUGHPUT_FIFTEEN_MINUTE_RATE_LABEL = "fifteenMinuteRate";

    public static final String THROUGHPUT_DECODE_COUNT_LABEL = "decodeThroughputCount";

    public static final String THROUGHPUT_WRITE_COUNT_LABEL = "writeThroughputCount";

    private ThroughputMetricConstants() {
    }
}
