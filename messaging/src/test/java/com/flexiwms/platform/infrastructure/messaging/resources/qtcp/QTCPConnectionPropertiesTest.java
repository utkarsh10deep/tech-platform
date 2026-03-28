package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QTCPConnectionPropertiesTest {

    @Test
    void validMinimalTrailerOnly() {
        QTCPConnectionProperties p = new QTCPConnectionProperties(
                "qtcp://h:1?trailer=X", "127.0.0.1", 9000, false, "", "Z");
        assertEquals("127.0.0.1", p.getHost());
        assertEquals(9000, p.getPort());
        assertFalse(p.getUseHeader());
        assertEquals("Z", p.getTrailer());
    }

    @Test
    void useHeaderRequiresNonEmptyHeader() {
        assertThrows(IllegalArgumentException.class,
                () -> new QTCPConnectionProperties("u", "h", 1, true, "", "T"));
    }

    @Test
    void rejectsEmptyHost() {
        assertThrows(IllegalArgumentException.class,
                () -> new QTCPConnectionProperties("u", "", 1, false, "", "T"));
    }

    @Test
    void rejectsInvalidPort() {
        assertThrows(IllegalArgumentException.class,
                () -> new QTCPConnectionProperties("u", "h", -1, false, "", "T"));
    }

    @Test
    void rejectsEmptyTrailer() {
        assertThrows(IllegalArgumentException.class,
                () -> new QTCPConnectionProperties("u", "h", 1, false, "", ""));
    }
}
