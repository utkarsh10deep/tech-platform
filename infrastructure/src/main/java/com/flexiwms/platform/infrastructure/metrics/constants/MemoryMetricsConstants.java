package com.flexiwms.platform.infrastructure.metrics.constants;

public class MemoryMetricsConstants {

    /**
     * The constant COMMITTED_MEMORY_GROUP.
     */
    public static final String MEMORY_METRICS_GROUP = "memoryMetrics";

    /**
     * The constant COMMITTED_MEMORY_LABEL.
     */
    public static final String COMMITTED_MEMORY_LABEL = "committedMemory";

    /**
     * The constant COLLECTION_COUNT_LABEL.
     */
    public static final String GC_METRICS_GROUP = "gcMetrics";

    /**
     * The constant GC_COLLECTION_COUNT_LABEL.
     */
    public static final String GC_COLLECTION_COUNT_LABEL = "gcCollectionCount";

    /**
     * The constant GC_COLLECTION_TIME_LABEL.
     */
    public static final String GC_COLLECTION_TIME_LABEL = "gcCollectionTime";

    /**
     * The constant USED_MEMORY_LABEL.
     */
    public static final String USED_MEMORY_LABEL = "usedMemory";

    public static final String MEMORY_INIT_LABEL = "initMemory";

    public static final String MEMORY_USED_LABEL = USED_MEMORY_LABEL;

    public static final String MEMORY_COMMITTED_LABEL = COMMITTED_MEMORY_LABEL;

    public static final String MEMORY_MAX_LABEL = "maxMemory";

    private MemoryMetricsConstants() {
        throw new UnsupportedOperationException(
                "Static member Utility class, can't be instantiated"
        );
    }
}

