package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QTCPReconnectPropertiesTest {

    @Test
    void recordHoldsTimeouts() {
        QTCPReconnectProperties r = new QTCPReconnectProperties(1, 2, 3, 4);
        assertEquals(1, r.reconnectDelay());
        assertEquals(2, r.readTimeout());
        assertEquals(3, r.writeTimeout());
        assertEquals(4, r.allTimeout());
    }
}
