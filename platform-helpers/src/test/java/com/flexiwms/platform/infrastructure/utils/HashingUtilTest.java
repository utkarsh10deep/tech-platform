package com.flexiwms.platform.infrastructure.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HashingUtilTest {

    @Test
    void hashFromUUID_modPositive_usesFloorMod() {
        String uuid = "abc";
        assertEquals(Math.floorMod(uuid.hashCode(), 5), HashingUtil.hashFromUUID(uuid, 5));
    }

    @Test
    void hashFromUUID_nullTreatedAsZero() {
        assertEquals(0, HashingUtil.hashFromUUID(null, 10));
    }

    @Test
    void hashFromUUID_modNonPositive_returnsZero() {
        assertEquals(0, HashingUtil.hashFromUUID("x", 0));
        assertEquals(0, HashingUtil.hashFromUUID("x", -3));
    }

    @Test
    void computeHashFixedLength_nonPositiveLength_returnsEmpty() {
        assertEquals("", HashingUtil.computeHashFixedLength("anything", 0));
        assertEquals("", HashingUtil.computeHashFixedLength("anything", -1));
    }

    @Test
    void computeHashFixedLength_truncatesToHexLength() {
        String hex = HashingUtil.computeHashFixedLength("hello", 8);
        assertEquals(8, hex.length());
        assertTrue(hex.matches("[0-9a-f]{8}"));
    }

    @Test
    void computeHashFixedLength_sameInputProducesSameOutput() {
        String a = HashingUtil.computeHashFixedLength("stable", 16);
        String b = HashingUtil.computeHashFixedLength("stable", 16);
        assertEquals(a, b);
    }
}
