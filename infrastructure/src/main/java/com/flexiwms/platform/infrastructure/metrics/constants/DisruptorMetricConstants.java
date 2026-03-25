package com.flexiwms.platform.infrastructure.metrics.constants;

public class DisruptorMetricConstants {

    public static final String DISRUPTOR_METRICS_GROUP = "disruptorMetrics";

    public static final String DISRUPTOR_INITIAL_SIZE_LABEL = "initSizeDisruptor";

    public static final String DISRUPTOR_CURRENT_SIZE_LABEL = "curSizeDisruptor";

    public static final String DISRUPTOR_NUM_OF_CONSUMERS_LABEL = "numConsumersDisruptor";

    private DisruptorMetricConstants() {
        throw new UnsupportedOperationException(
                "Static member Utility class, can't be instantiated"
        );
    }
}

