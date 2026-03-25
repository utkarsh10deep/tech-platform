package com.flexiwms.platform.infrastructure.metrics.common;

import java.util.List;

public interface MetricInterface {
    List<Metric> get(Metric.MetricBuilder metricBuilder);
}
