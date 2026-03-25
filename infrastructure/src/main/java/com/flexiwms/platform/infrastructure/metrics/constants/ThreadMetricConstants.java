package com.flexiwms.platform.infrastructure.metrics.constants;

public final class ThreadMetricConstants {

    public static final String THREAD_METRICS_GROUP = "Thread";

    public static final String THREAD_COUNT_LABEL = "threadCount";
    public static final String DAEMON_THREAD_COUNT_LABEL = "daemonThreadCount";
    public static final String PEAK_THREAD_COUNT_LABEL = "peakThreadCount";
    public static final String CPU_TIME_LABEL = "cpuTime";
    public static final String CPU_TIME_PCT_LABEL = "cpuTimePct";
    public static final String CPU_TIME_DELTA_LABEL = "cpuTimeDelta";
    public static final String CPU_TIME_DELTA_PCT_LABEL = "cpuTimeDeltaPct";
    public static final String USR_TIME_PCT_LABEL = "usrTimePct";
    public static final String USR_TIME_DELTA_LABEL = "usrTimeDelta";
    public static final String USR_TIME_DELTA_PCT_LABEL = "usrTimeDeltaPct";
    public static final String THREAD_STATE_LABEL = "threadState";

    private ThreadMetricConstants() {
    }
}
