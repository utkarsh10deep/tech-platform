package com.flexiwms.platform.infrastructure.metrics.metricsBeans;

import com.flexiwms.platform.infrastructure.data.ObjectPoolItemBookKeeping;
import com.flexiwms.platform.infrastructure.metrics.common.MetricInterface;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

/**
 * The type Platform metrics is base class for all the Platform Metrics.
 *
 * @param <T> the type parameter
 */
public abstract class PlatformMetrics<T extends PlatformMetrics<T>> extends ObjectPoolItemBookKeeping implements ObjectPool.ObjectPoolItem<T>, MetricInterface {
    /**
     * Time field to indicate when the metrics was collected.
     */
    private long metricsRecordingTime;

    private transient ObjectPool.Disposer<T> disposer;

    /**
     * Gets metrics recording time.
     *
     * @return the metrics recording time
     */
    public Long getMetricsRecordingTime() { return metricsRecordingTime; }

    /**
     * This method sets the metrics recording time in mills,
     *
     * @param metricsRecordingTime metrics recording time in mills
     */
    protected void setMetricsRecordingTime(long metricsRecordingTime) {
        this.metricsRecordingTime = metricsRecordingTime;
    }

    /**
     * This method sets the metrics recording time in mills.
     */
    protected void setMetricsRecordingTime() { this.metricsRecordingTime = System.currentTimeMillis(); }

    /**
     * This method provides metrics recording time in UTC format.
     *
     * @return metrics recording time in UTC format
     */
    public String getMetricsRecordingTimeUTC() {
        return ZonedDateTime.ofInstant(Instant.ofEpochMilli(metricsRecordingTime), ZoneOffset.UTC).toString();
    }

    /**
     * Initialize method initialize pool with supplied disposer.
     *
     * @param disposer The disposer that should be invoked to initialize the pool
     * @return return the child class of PlatformMetrics
     */
    @SuppressWarnings("unchecked")
    public T initialize(ObjectPool.Disposer<T> disposer) {
        this.disposer = disposer;
        return (T) this;
    }

    /**
     * Dispose method to dispose object and return it back to the pool.
     */
    @SuppressWarnings("unchecked")
    public void dispose() {
        if (disposer != null) {
            disposer.dispose((T) this);
        }
    }
}
