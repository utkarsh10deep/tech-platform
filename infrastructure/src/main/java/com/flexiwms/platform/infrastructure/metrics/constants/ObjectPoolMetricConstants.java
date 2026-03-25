package com.flexiwms.platform.infrastructure.metrics.constants;

public class ObjectPoolMetricConstants {

    /**
     * Constant for MemoryMetrics used in PoolLeak Metrics
     */
    public static final String OBJECT_POOL_LEAK_METRICS_GROUP = "poolLeakMetrics";

    /**
     * Constant for object pool put used in PoolLeak Metrics
     */
    public static final String OBJECT_POOL_PUT_METRICS_LABEL = "Put";

    /**
     * Constant for object pool get used in PoolLeak Metrics
     */
    public static final String OBJECT_POOL_GET_METRICS_LABEL = "Get";

    /**
     * Constant for object pool hit used in PoolLeak Metrics
     */
    public static final String OBJECT_POOL_HIT_METRICS_LABEL = "Hit";

    /**
     * Constant for object pool miss used in PoolLeak Metrics
     */
    public static final String OBJECT_POOL_MISS_METRICS_LABEL = "Miss";

    /**
     * Constant for object pool growth used in PoolLeak Metrics
     */
    public static final String OBJECT_POOL_GROWTH_METRICS_LABEL = "Growth";

    /**
     * Constant for object pool evict used in PoolLeak Metrics
     */
    public static final String OBJECT_POOL_EVICT_METRICS_LABEL = "Evict";

    /**
     * Constant for object pool dwash used in PoolLeak Metrics
     */
    public static final String OBJECT_POOL_DWASH_METRICS_LABEL = "DWash";

    /** Alias for pool leak stats / debug output (same series as {@link #OBJECT_POOL_DWASH_METRICS_LABEL}). */
    public static final String OBJECT_POOL_WASH_METRICS_LABEL = OBJECT_POOL_DWASH_METRICS_LABEL;

    /**
     * Constant for object pool capacity used in PoolLeak Metrics
     */
    public static final String OBJECT_POOL_CAPACITY_METRICS_LABEL = "Capacity";

    /**
     * Constant for object pool size used in PoolLeak Metrics
     */
    public static final String OBJECT_POOL_SIZE_METRICS_LABEL = "Size";

    /**
     * Constant for object pool preAllocate used in PoolLeak Metrics
     */
    public static final String OBJECT_POOL_PREALLOCATE_METRICS_LABEL = "PreAllocate";

    private ObjectPoolMetricConstants() {
        throw new UnsupportedOperationException(
                "Static member Utility class, can't be instantiated"
        );
    }
}

