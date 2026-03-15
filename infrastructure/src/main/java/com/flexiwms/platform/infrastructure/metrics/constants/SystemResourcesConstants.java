package com.flexiwms.platform.infrastructure.metrics.constants;

/**
 * The interface Constants.
 */
public class SystemResourcesConstants {

    /**
     * The constant THREAD_METRICS_GROUP.
     */
    public static final String THREAD_METRICS_GROUP = "threadMetrics";

    /**
     * The constant THREAD_COUNT_LABEL.
     */
    public static final String THREAD_COUNT_LABEL = "threadCount";

    /**
     * The constant CPU_TIME_LABEL.
     */
    public static final String CPU_TIME_LABEL = "cpuTime";

    /**
     * The constant CPU_TIME_PCT_LABEL.
     */
    public static final String CPU_TIME_PCT_LABEL = "cpuTimePct";

    /**
     * The constant CPU_TIME_DELTA_LABEL.
     */
    public static final String CPU_TIME_DELTA_LABEL = "cpuTimeDelta";

    /**
     * The constant CPU_TIME_DELTA_PCT_LABEL.
     */
    public static final String CPU_TIME_DELTA_PCT_LABEL = "cpuTimeDeltaPct";

    /**
     * The constant USR_TIME_PCT_LABEL.
     */
    public static final String USR_TIME_PCT_LABEL = "userTimePct";

    /**
     * The constant USR_TIME_DELTA_LABEL.
     */
    public static final String USR_TIME_DELTA_LABEL = "userTimeDelta";

    /**
     * The constant USR_TIME_DELTA_PCT_LABEL.
     */
    public static final String USR_TIME_DELTA_PCT_LABEL = "userTimeDeltaPct";

    /**
     * The constant DAEMON_THREAD_COUNT_LABEL.
     */
    public static final String DAEMON_THREAD_COUNT_LABEL = "daemonThreadCount";

    /**
     * The constant PEAK_THREAD_COUNT_LABEL.
     */
    public static final String PEAK_THREAD_COUNT_LABEL = "peakThreadCount";

    /**
     * The constant THREAD_STATE_LABEL.
     */
    public static final String THREAD_STATE_LABEL = "threadState";

    private SystemResourcesConstants() {
        throw new UnsupportedOperationException(
                "Static member Utility class, can't be instantiated"
        );
    }
}

