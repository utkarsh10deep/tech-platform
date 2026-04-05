package com.flexiwms.platform.infrastructure.utils;

import org.junit.jupiter.api.Test;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DateTimeUtilTest {

    @Test
    void getUtcNow_and_getDefault_useUTC() {
        assertEquals(ZoneOffset.UTC, DateTimeUtil.getUtcNow().getOffset());
        assertEquals(ZoneOffset.UTC, DateTimeUtil.getDefault().getOffset());
    }

    @Test
    void fromString_nullOrBlank_returnsUtcNow() {
        assertEquals(ZoneOffset.UTC, DateTimeUtil.fromString(null).getOffset());
        assertEquals(ZoneOffset.UTC, DateTimeUtil.fromString("").getOffset());
        assertEquals(ZoneOffset.UTC, DateTimeUtil.fromString("   ").getOffset());
    }

    @Test
    void fromString_parsesIsoZonedDateTime() {
        ZonedDateTime zdt = DateTimeUtil.fromString("2020-01-15T10:00:00Z");
        assertEquals(2020, zdt.getYear());
        assertEquals(1, zdt.getMonthValue());
    }

    @Test
    void toString_null_returnsEmpty() {
        assertEquals("", DateTimeUtil.toString(null));
    }

    @Test
    void toString_roundTrip() {
        ZonedDateTime z = ZonedDateTime.parse("2021-06-01T12:30:00+00:00");
        String s = DateTimeUtil.toString(z);
        assertTrue(s.contains("2021"));
    }

    @Test
    void nanoTimeToStr_scales() {
        assertTrue(DateTimeUtil.nanoTimeToStr(500).contains("ns"));
        assertTrue(DateTimeUtil.nanoTimeToStr(5_000).contains("µs"));
        assertTrue(DateTimeUtil.nanoTimeToStr(5_000_000).contains("ms"));
        assertTrue(DateTimeUtil.nanoTimeToStr(2_000_000_000L).contains("s"));
    }
}
