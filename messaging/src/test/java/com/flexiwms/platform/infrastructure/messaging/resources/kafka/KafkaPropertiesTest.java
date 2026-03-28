package com.flexiwms.platform.infrastructure.messaging.resources.kafka;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KafkaPropertiesTest {

    @Test
    void accessors() {
        KafkaProperties kp = new KafkaProperties("t", 2, 7L);
        assertEquals("t", kp.getTopic());
        assertEquals(2, kp.getPartition());
        assertEquals(7L, kp.getOffset());
        kp.setTopic("x");
        kp.setPartition(1);
        kp.setOffset(3L);
        assertEquals("x", kp.getTopic());
        assertEquals(1, kp.getPartition());
        assertEquals(3L, kp.getOffset());
    }
}
