package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;

import static org.junit.jupiter.api.Assertions.*;

class QTCPResourceParseTest {

    @Test
    void scheme() {
        assertEquals(QTCPResource.SCHEME, new QTCPResource().getScheme());
    }

    @Test
    void parsePopulatesConnectionAndDefaults() throws URISyntaxException {
        QTCPDefinition def = (QTCPDefinition) new QTCPResource()
                .parse("qtcp://127.0.0.1:4000?trailer=%0A&reconnectdelay=3000");
        assertEquals("127.0.0.1", def.getHost());
        assertEquals(4000, def.getPort());
        assertEquals(3000L, def.getReconnectDelay());
        assertEquals(60000L, def.getReadTimeout());
    }

    @Test
    void getHostNameResolvesLiteralIp() {
        assertEquals("127.0.0.1", QTCPDefinition.getHostName("127.0.0.1"));
    }
}
