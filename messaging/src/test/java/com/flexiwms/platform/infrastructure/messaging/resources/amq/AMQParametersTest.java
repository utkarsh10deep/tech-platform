package com.flexiwms.platform.infrastructure.messaging.resources.amq;

import com.flexiwms.platform.infrastructure.operation.consume.CheckpointBehavior;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AMQParametersTest {

    @Test
    void fluentSettersRoundTrip() {
        AMQParameters p = new AMQParameters()
                .setConsumeAsync(true)
                .setIsArchivalEnabled(false)
                .setPollDelay(100)
                .setDeliveryDelay(5)
                .setCheckpointBehavior(CheckpointBehavior.MANUAL)
                .setCheckpointFrequency(10)
                .setAuthId("auth")
                .setSelector("sel")
                .setMessageType("bytes")
                .setArchivalSink("sink")
                .setHeaders(Map.of("k", "v"));

        assertTrue(p.isConsumeAsync());
        assertFalse(p.isArchivalEnabled());
        assertEquals(100, p.getPollDelay());
        assertEquals(5, p.getDeliveryDelay());
        assertEquals(CheckpointBehavior.MANUAL, p.getCheckpointBehavior());
        assertEquals(10, p.getCheckpointFrequency());
        assertEquals("auth", p.getAuthId());
        assertEquals("sel", p.getSelector());
        assertEquals("bytes", p.getMessageType());
        assertEquals("sink", p.getArchivalSink());
        assertEquals(Map.of("k", "v"), p.getHeaders());
    }
}
