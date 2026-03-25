package com.flexiwms.platform.infrastructure.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObjectPoolSettingsTest {

    @Test
    void defaults_thenMutate() {
        ObjectPoolSettings s = new ObjectPoolSettings();
        assertFalse(s.isDetachWashEnable());
        assertEquals(2, s.getNumOfConsumers());
        assertEquals(1024, s.getBufferSize());

        s.setDetachWashEnable(true);
        s.setNumOfConsumers(4);
        s.setBufferSize(2048);

        assertTrue(s.isDetachWashEnable());
        assertEquals(4, s.getNumOfConsumers());
        assertEquals(2048, s.getBufferSize());
    }
}
