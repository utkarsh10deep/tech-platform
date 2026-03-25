package com.flexiwms.platform.infrastructure.metrics.metricsBeans;

import com.flexiwms.platform.infrastructure.metrics.common.Category;
import com.flexiwms.platform.infrastructure.metrics.common.Metric;
import com.flexiwms.platform.infrastructure.metrics.common.Metric.MetricBuilder;
import com.flexiwms.platform.infrastructure.metrics.common.Units;
import com.flexiwms.platform.infrastructure.metrics.common.Units.Unit;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class IndividualAppMetrics extends PlatformMetrics<IndividualAppMetrics> {

    private static final IndividualAppMetrics.Factory factory = new IndividualAppMetrics.Factory();

    private static final ObjectPool<IndividualAppMetrics> entityPool =
            ObjectPool.create(
                    "individualAppMetrics",
                    "IndividualAppMetrics",
                    factory,
                    ObjectPool.PoolAttributes.create()
                            .setIsThreadSafe(true)
                            .setInitCapacity(64)
                            .setShouldPreAllocate(true)
            );

    private final List<Metric> metricsCache = new ArrayList<>();

    private String group;
    private String tag;
    private Map<String, String> tags;
    private Category category;
    private String label;
    private long value;

    @Nullable
    private String correlationId;

    @Nullable
    private String spanId;

    @Nullable
    private String parentId;

    private Unit unit;

    private IndividualAppMetrics() {
        this.tags = new HashMap<>();
    }

    public static IndividualAppMetrics create() {
        final var individualAppMetrics = entityPool.get();
        individualAppMetrics.setMetricsRecordingTime();
        return individualAppMetrics;
    }

    @Override
    public IndividualAppMetrics reset() {
        this.group = "";
        this.category = Category.UNKNOWN;
        this.value = 0L;
        this.tag = "";
        this.tags.clear();
        this.label = "";
        this.correlationId = "";
        this.parentId = "";
        this.spanId = "";
        this.unit = Units.Default.NOT_SET;
        this.metricsCache.clear();
        setMetricsRecordingTime(0);
        return this;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public Map<String, String> getTags() {
        return tags;
    }

    public void setTags(Map<String, String> tags) {
        this.tags = tags != null ? tags : new HashMap<>();
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public long getValue() {
        return value;
    }

    public void setValue(long value) {
        this.value = value;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public String getSpanId() {
        return spanId;
    }

    public void setSpanId(String spanId) {
        this.spanId = spanId;
    }

    public String getParentId() {
        return parentId;
    }

    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    public Unit getUnit() {
        return unit;
    }

    public void setUnit(Unit unit) {
        this.unit = unit;
    }

    @Override
    public List<Metric> get(MetricBuilder metricBuilder) {
        final var metricsRecordingTimeUTC = getMetricsRecordingTimeUTC();

        final var metric = MetricBuilder.aMetric()
                .withPartialBuilder(metricBuilder)
                .withCategory(category)
                .withGroup(group)
                .withLabel(label)
                .withValue(value)
                .withTag(tag)
                .withTags(tags)
                .withUnit(unit)
                .withCorrelationId(correlationId)
                .withSpanId(spanId)
                .withParentId(parentId)
                .withMetricsRecordingTime(metricsRecordingTimeUTC)
                .build();

        this.metricsCache.add(metric);
        return this.metricsCache;
    }

    /**
     * Factory for creating Objects. If any class wants to use the pool they need to define factory
     * and implement methods.
     */
    private static final class Factory implements ObjectPool.ObjectFactory<IndividualAppMetrics> {

        @Override
        public IndividualAppMetrics createItem(final ObjectPool.Disposer<IndividualAppMetrics> disposer) {
            return new IndividualAppMetrics().initialize(disposer);
        }

        @Override
        public IndividualAppMetrics[] createItemArray(int size) {
            return new IndividualAppMetrics[size];
        }
    }
}

