package com.flexiwms.core.handlers;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HandlerSettingsTest {

    @Test
    void constructorAndGetters_returnConfiguredValues() {
        var settings = new HandlerSettings(
                "kafka://source",
                "sql://sink",
                "json",
                "xml"
        );

        assertEquals("kafka://source", settings.getSource());
        assertEquals("sql://sink", settings.getSink());
        assertEquals("json", settings.getSourceAdapter());
        assertEquals("xml", settings.getSinkAdapter());
    }
}
