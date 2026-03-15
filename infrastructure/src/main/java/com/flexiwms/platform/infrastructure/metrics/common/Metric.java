package com.flexiwms.platform.infrastructure.metrics.common;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import com.flexiwms.platform.infrastructure.data.ObjectPoolItemBookKeeping;
import com.flexiwms.platform.infrastructure.metrics.common.Units.Default;
import com.flexiwms.platform.infrastructure.metrics.common.Units.Unit;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;

import java.util.HashMap;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_ABSENT)
@JsonDeserialize(builder = Metric.MetricBuilder.class)
public class Metric extends ObjectPoolItemBookKeeping
        implements ObjectPool.ObjectPoolItem<Metric> {

    @JsonIgnore
    public static final int INIT_CAPACITY = 8;

    @JsonIgnore
    private static final Metric.Factory factory = new Metric.Factory();

    @JsonIgnore
    private static final ObjectPool<Metric> entityPool =
            ObjectPool.create(
                    "metric",
                    "Metric",
                    factory,
                    ObjectPool.PoolAttributes.create()
                            .setIsThreadSafe(true)
                            .setInitCapacity(INIT_CAPACITY)
                            .setShouldPreAllocate(true)
            );

    @JsonIgnore
    private final StringBuilder sb;

    @JsonIgnore
    private transient ObjectPool.Disposer<Metric> disposer;

    private String group;
    private String tag;
    private Map<String, String> tags;
    private Category category;
    private String label;
    private long value;
    private long collectionTime;
    private Unit unit;
    private String correlationId;
    private String spanId;
    private String parentId;
    private String metricsRecordingTime;
    private String facilityId;
    private String environmentType;

    private Metric() {
        sb = new StringBuilder();
        tags = new HashMap<>();
    }

    private static Metric create() {
        return entityPool.get();
    }

    @Override
    public Metric initialize(ObjectPool.Disposer<Metric> disposer) {
        this.disposer = disposer;
        return this;
    }

    @Override
    public Metric reset() {
        this.group = "";
        this.tag = "";
        this.tags.clear();
        this.category = Category.UNKNOWN;
        this.label = "";
        this.value = 0;
        this.collectionTime = 0;
        this.unit = Default.NOT_SET;
        this.correlationId = "";
        this.spanId = "";
        this.parentId = "";
        this.metricsRecordingTime = "";
        this.facilityId = "";
        this.environmentType = "";
        sb.delete(0, sb.length());
        return this;
    }

    public void dispose() {
        if (disposer != null) {
            disposer.dispose(this);
        }
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public long getValue() {
        return value;
    }

    public void setValue(Long value) {
        this.value = value;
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

    public long getCollectionTime() {
        return collectionTime;
    }

    public void setCollectionTime(long collectionTime) {
        this.collectionTime = collectionTime;
    }

    public Unit getUnit() {
        return unit;
    }

    public void setUnit(Unit unit) {
        this.unit = unit;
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

    public String getFacilityId() {
        return facilityId;
    }

    public void setFacilityId(String facilityId) {
        this.facilityId = facilityId;
    }

    public String getEnvironmentType() {
        return environmentType;
    }

    public void setEnvironmentType(String environmentType) {
        this.environmentType = environmentType;
    }

    public String getMetricsRecordingTime() {
        return metricsRecordingTime;
    }

    public void setMetricsRecordingTime(String metricsRecordingTime) {
        this.metricsRecordingTime = metricsRecordingTime;
    }

    @Override
    public String toString() {
        sb.delete(0, sb.length());
        sb.append("Metric{");
        sb.append("disposer=").append(disposer);
        sb.append(", facilityId='").append(facilityId).append('\'');
        sb.append(", environmentType='").append(environmentType).append('\'');
        sb.append(", group='").append(group).append('\'');
        sb.append(", tag='").append(tag).append('\'');
        sb.append(", tags=").append(tags);
        sb.append(", category=").append(category);
        sb.append(", label='").append(label).append('\'');
        sb.append(", value=").append(value);
        sb.append(", collectionTime=").append(collectionTime);
        sb.append(", unit=").append(unit);
        sb.append(", correlationId='").append(correlationId).append('\'');
        sb.append(", spanId='").append(spanId).append('\'');
        sb.append(", parentId='").append(parentId).append('\'');
        sb.append('}');
        return sb.toString();
    }

    private static final class Factory implements ObjectPool.ObjectFactory<Metric> {

        @Override
        public Metric createItem(ObjectPool.Disposer<Metric> disposer) {
            return new Metric().initialize(disposer);
        }

        @Override
        public Metric[] createItemArray(int size) {
            return new Metric[size];
        }
    }

    @JsonPOJOBuilder(buildMethodName = "build")
    public static final class MetricBuilder
            extends ObjectPoolItemBookKeeping
            implements ObjectPool.ObjectPoolItem<MetricBuilder> {

        private static final MetricBuilder.Factory factory = new MetricBuilder.Factory();

        private static final ObjectPool<MetricBuilder> entityPool =
                ObjectPool.create(
                        "MetricBuilder",
                        "MetricBuilder",
                        factory,
                        ObjectPool.PoolAttributes.create()
                                .setIsThreadSafe(true)
                                .setInitCapacity(INIT_CAPACITY)
                                .setShouldPreAllocate(true)
                );

        private String group;
        private String tag;
        private Map<String, String> tags;
        private Category category;
        private String label;
        private long value;
        private long collectionTime;
        private Unit unit = Default.NOT_SET;
        private String correlationId;
        private String spanId;
        private String parentId;
        private String metricsRecordingTime;
        private String facilityId;
        private String environmentType;

        private ObjectPool.Disposer<MetricBuilder> disposer;

        private MetricBuilder() {}

        public static MetricBuilder aMetric() {
            return entityPool.get();
        }
        public MetricBuilder withPartialBuilder(final MetricBuilder partialBuilder) {
            this.withFacilityId(partialBuilder.facilityId);
            this.withEnvironmentType(partialBuilder.environmentType);
            this.withTag(partialBuilder.tag);
            this.withTags(partialBuilder.tags);
            this.withGroup(partialBuilder.group);
            this.withTag(partialBuilder.tag);
            this.withCategory(partialBuilder.category);
            this.withLabel(partialBuilder.label);
            this.withValue(partialBuilder.value);
            this.withCollectionTime(partialBuilder.collectionTime);
            this.withUnit(partialBuilder.unit);
            this.withCorrelationId(partialBuilder.correlationId);
            this.withSpanId(partialBuilder.spanId);
            this.withParentId(partialBuilder.parentId);
            return this;
        }

        public MetricBuilder withFacilityId(String facilityId) {
            this.facilityId = facilityId;
            return this;
        }

        public MetricBuilder withEnvironmentType(String environmentType) {
            this.environmentType = environmentType;
            return this;
        }

        /** With group metric builder. */
        public MetricBuilder withGroup(String group) {
            this.group = group;
            return this;
        }

        /** With tag metric builder. */
        public MetricBuilder withTag(String tag) {
            this.tag = tag;
            return this;
        }

        /** With tags metric builder. */
        public MetricBuilder withTags(Map<String, String> tags) {
            this.tags = tags;
            return this;
        }

        /** With category metric builder. */
        public MetricBuilder withCategory(Category category) {
            this.category = category;
            return this;
        }

        /** With label metric builder. */
        public MetricBuilder withLabel(String label) {
            this.label = label;
            return this;
        }

        /** With value metric builder. */
        public MetricBuilder withValue(long value) {
            this.value = value;
            return this;
        }

        /** With collection time metric builder. */
        public MetricBuilder withCollectionTime(long collectionTime) {
            this.collectionTime = collectionTime;
            return this;
        }

        /** With unit metric builder. */
        public MetricBuilder withUnit(Unit unit) {
            this.unit = unit;
            return this;
        }

        /** With correlation id metric builder. */
        public MetricBuilder withCorrelationId(String correlationId) {
            this.correlationId = correlationId;
            return this;
        }

        /** With span id metric builder. */
        public MetricBuilder withSpanId(String spanId) {
            this.spanId = spanId;
            return this;
        }

        /** With parent id metric builder. */
        public MetricBuilder withParentId(String parentId) {
            this.parentId = parentId;
            return this;
        }

        /** With metrics recording time metric builder. */
        public MetricBuilder withMetricsRecordingTime(String metricsRecordingTime) {
            this.metricsRecordingTime = metricsRecordingTime;
            return this;
        }

        /** Build metric. */
        public Metric build() {
            Metric metric = create();

            metric.setGroup(group);
            metric.setTag(tag);
            metric.setTags(tags);
            metric.setCategory(category);
            metric.setLabel(label);
            metric.setValue(value);
            metric.setCollectionTime(collectionTime);
            metric.setUnit(unit);
            metric.setCorrelationId(correlationId);
            metric.setSpanId(spanId);
            metric.setParentId(parentId);
            metric.setMetricsRecordingTime(metricsRecordingTime);
            metric.setFacilityId(facilityId);
            metric.setEnvironmentType(environmentType);

            this.dispose();
            return metric;
        }

        @Override
        public MetricBuilder initialize(ObjectPool.Disposer<MetricBuilder> disposer) {
            this.disposer = disposer;
            return this;
        }

        @Override
        public MetricBuilder reset() {
            this.group = "";
            this.tag = "";
            this.tags = null;
            this.category = Category.UNKNOWN;
            this.label = "";
            this.value = 0;
            this.collectionTime = 0;
            this.unit = Default.NOT_SET;
            this.correlationId = "";
            this.spanId = "";
            this.parentId = "";
            this.metricsRecordingTime = "";
            this.facilityId = "";
            this.environmentType = "";
            return this;
        }

        public void dispose() {
            if (disposer != null) {
                disposer.dispose(this);
            }
        }

        private static final class Factory implements ObjectPool.ObjectFactory<MetricBuilder> {

            @Override
            public MetricBuilder createItem(final ObjectPool.Disposer<MetricBuilder> disposer) {
                return new MetricBuilder().initialize(disposer);
            }

            @Override
            public MetricBuilder[] createItemArray(int size) {
                return new MetricBuilder[size];
            }
        }
    }
}

