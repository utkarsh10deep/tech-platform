package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QTCPOnActionMessagesTest {

    @Test
    void enableFlagsWhenMessagesNonEmpty() {
        QTCPOnActionMessages m = new QTCPOnActionMessages("c", "d", "u", "e", "i");
        assertTrue(m.getEnableOnConnectNotify());
        assertEquals("c", m.getOnConnectMessage());
        assertTrue(m.getEnableOnDisconnectNotify());
        assertTrue(m.getEnableOnUnregisteredNotify());
        assertTrue(m.getEnableOnErrorNotify());
        assertTrue(m.getEnableOnIdleStateNotify());
    }

    @Test
    void allDisabledWhenEmptyStrings() {
        QTCPOnActionMessages m = new QTCPOnActionMessages("", "", "", "", "");
        assertFalse(m.getEnableOnConnectNotify());
        assertFalse(m.getEnableOnDisconnectNotify());
    }
}
