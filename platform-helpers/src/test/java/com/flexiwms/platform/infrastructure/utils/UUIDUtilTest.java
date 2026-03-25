package com.flexiwms.platform.infrastructure.utils;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UUIDUtilTest {

    @RepeatedTest(5)
    void newUUIDWithoutDashes_hasNoHyphens_andExpectedLength() {
        String id = UUIDUtil.newUUIDWithoutDashes();
        assertFalse(id.contains("-"));
        assertEquals(32, id.length());
        assertTrue(id.matches("[0-9a-f]{32}"));
    }

    @Test
    void hashFromNewUUID_modPositive_returnsInRange() {
        int mod = 7;
        for (int i = 0; i < 20; i++) {
            int h = UUIDUtil.hashFromNewUUID(mod);
            assertTrue(h >= 0 && h < mod);
        }
    }

    @Test
    void hashFromNewUUID_modNonPositive_returnsZero() {
        assertEquals(0, UUIDUtil.hashFromNewUUID(0));
        assertEquals(0, UUIDUtil.hashFromNewUUID(-1));
    }
}
