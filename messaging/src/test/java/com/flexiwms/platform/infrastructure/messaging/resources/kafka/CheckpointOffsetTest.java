package com.flexiwms.platform.infrastructure.messaging.resources.kafka;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CheckpointOffsetTest {

    @Test
    void offsetAndCompletionFlag() {
        CheckpointOffset co = new CheckpointOffset(42L);
        assertEquals(42L, co.offset());
        assertFalse(co.isCompleted());
        co.setCompleted(true);
        assertTrue(co.isCompleted());
    }
}
