package com.flexiwms.core.common;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MetricsPropertiesTest {

    @Test
    void builder_populatesAllFields() {
        var labels = Set.of("decode_elapsed_time", "writer_elapsed_time");

        MetricsProperties properties = new MetricsProperties.MetricsPropertiesBuilder()
                .withMetricsCollectionEnabled(true)
                .withMetricsSinkURI("kafka://metrics")
                .withMetricsCollectionDuration(15_000L)
                .withMetricsThreadStatsToPrint(4)
                .withLogWriterWhitelistLabels(labels)
                .withMetricsWritersStdoutEnabled(false)
                .withMetricsWritersPrometheusEnabled(true)
                .withMetricsWritersLogEnabled(true)
                .build();

        assertTrue(properties.getMetricsCollectionEnabled());
        assertEquals("kafka://metrics", properties.getMetricsSinkURI());
        assertEquals(15_000L, properties.getMetricsCollectionDuration());
        assertEquals(4, properties.getMetricsThreadStatsToPrint());
        assertEquals(labels, properties.getLogWriterWhitelistLabels());
        assertFalse(properties.getMetricsWritersStdoutEnabled());
        assertTrue(properties.getMetricsWritersPrometheusEnabled());
        assertTrue(properties.getMetricsWritersLogEnabled());
    }
}
