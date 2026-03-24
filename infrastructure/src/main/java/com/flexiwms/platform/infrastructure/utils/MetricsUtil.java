package com.flexiwms.platform.infrastructure.utils;


import com.flexiwms.platform.infrastructure.metrics.MetricsCollector;
import com.flexiwms.platform.infrastructure.metrics.common.Category;
import com.flexiwms.platform.infrastructure.metrics.metricsBeans.IndividualAppMetrics;
import com.flexiwms.platform.infrastructure.tracing.CorrelationId;

import java.util.Map;

import static com.flexiwms.platform.infrastructure.metrics.common.Units.TimeUnit.MICROSECONDS;

public final class MetricsUtil {

    private MetricsUtil() {
    }

    private static IndividualAppMetrics returnAppMetricObject(String group,
                                                              String label,
                                                              String tag,
                                                              Category category) {
        IndividualAppMetrics individualAppMetric = IndividualAppMetrics.create();
        individualAppMetric.setGroup(group);
        individualAppMetric.setLabel(label);
        individualAppMetric.setTag(tag);
        individualAppMetric.setCategory(category);

        individualAppMetric.setCorrelationId(CorrelationId.getTraceId());
        individualAppMetric.setSpanId(CorrelationId.getSpanId());
        individualAppMetric.setParentId(CorrelationId.getTraceId());

        return individualAppMetric;
    }

    private static IndividualAppMetrics returnAppMetricObjectWithTags(String group,
                                                                      String label,
                                                                      Map<String, String> tags,
                                                                      Category category) {
        IndividualAppMetrics individualAppMetric = IndividualAppMetrics.create();
        individualAppMetric.setGroup(group);
        individualAppMetric.setLabel(label);
        individualAppMetric.setTags(tags);
        individualAppMetric.setCategory(category);

        individualAppMetric.setCorrelationId(CorrelationId.getTraceId());
        individualAppMetric.setSpanId(CorrelationId.getSpanId());
        individualAppMetric.setParentId(CorrelationId.getTraceId());

        return individualAppMetric;
    }

    public static void createAndIncrementCounterMetric(String group,
                                                       String label,
                                                       String tag) {
        createAndRecordCounterMetric(group, label, tag, 1);
    }

    public static void createAndIncrementCounterMetric(String group,
                                                       String label,
                                                       String tag,
                                                       long incrementBy) {
        createAndRecordCounterMetric(group, label, tag, incrementBy);
    }

    public static void createAndRecordCounterMetric(String group,
                                                    String label,
                                                    String tag,
                                                    long value) {
        IndividualAppMetrics individualAppMetric =
                returnAppMetricObject(group, label, tag, Category.COUNTER);
        individualAppMetric.setValue(value);
        MetricsCollector.getInstance().recordAppMetrics(individualAppMetric);
    }

    public static void createAndRecordGaugeMetric(String group,
                                                  String label,
                                                  String tag,
                                                  long value) {
        IndividualAppMetrics individualAppMetric =
                returnAppMetricObject(group, label, tag, Category.GAUGE);
        individualAppMetric.setValue(value);
        MetricsCollector.getInstance().recordAppMetrics(individualAppMetric);
    }

    public static void createAndRecordHistogramMetricValueInNanos(String group,
                                                                  String label,
                                                                  String tag,
                                                                  long valueInNanos) {
        IndividualAppMetrics individualAppMetric =
                returnAppMetricObject(group, label, tag, Category.LATENCY);
        individualAppMetric.setValue(valueInNanos / 1000);
        individualAppMetric.setUnit(MICROSECONDS);
        MetricsCollector.getInstance().recordAppMetrics(individualAppMetric);
    }

    public static void createAndRecordHistogramMetricValueInMillis(String group,
                                                                   String label,
                                                                   String tag,
                                                                   long valueInMillis) {
        IndividualAppMetrics individualAppMetric =
                returnAppMetricObject(group, label, tag, Category.LATENCY);
        individualAppMetric.setValue(valueInMillis * 1000);
        individualAppMetric.setUnit(MICROSECONDS);
        MetricsCollector.getInstance().recordAppMetrics(individualAppMetric);
    }

    public static void createAndIncrementCounterMetric(String group,
                                                       String label,
                                                       Map<String, String> tags) {
        createAndRecordCounterMetric(group, label, tags, 1);
    }

    public static void createAndIncrementCounterMetric(String group,
                                                       String label,
                                                       Map<String, String> tags,
                                                       long incrementBy) {
        createAndRecordCounterMetric(group, label, tags, incrementBy);
    }

    public static void createAndRecordCounterMetric(String group,
                                                    String label,
                                                    Map<String, String> tags,
                                                    long value) {
        IndividualAppMetrics individualAppMetric =
                returnAppMetricObjectWithTags(group, label, tags, Category.COUNTER);
        individualAppMetric.setValue(value);
        MetricsCollector.getInstance().recordAppMetrics(individualAppMetric);
    }

    public static void createAndRecordGaugeMetric(String group,
                                                  String label,
                                                  Map<String, String> tags,
                                                  long value) {
        IndividualAppMetrics individualAppMetric =
                returnAppMetricObjectWithTags(group, label, tags, Category.GAUGE);
        individualAppMetric.setValue(value);
        MetricsCollector.getInstance().recordAppMetrics(individualAppMetric);
    }

    public static void createAndRecordHistogramMetricValueInNanos(String group,
                                                                  String label,
                                                                  Map<String, String> tags,
                                                                  long valueInNanos) {
        IndividualAppMetrics individualAppMetric =
                returnAppMetricObjectWithTags(group, label, tags, Category.LATENCY);
        individualAppMetric.setValue(valueInNanos / 1000);
        individualAppMetric.setUnit(MICROSECONDS);
        MetricsCollector.getInstance().recordAppMetrics(individualAppMetric);
    }

    public static void createAndRecordHistogramMetricValueInMillis(String group,
                                                                   String label,
                                                                   Map<String, String> tags,
                                                                   long valueInMillis) {
        IndividualAppMetrics individualAppMetric =
                returnAppMetricObjectWithTags(group, label, tags, Category.LATENCY);
        individualAppMetric.setValue(valueInMillis * 1000);
        individualAppMetric.setUnit(MICROSECONDS);
        MetricsCollector.getInstance().recordAppMetrics(individualAppMetric);
    }
}
