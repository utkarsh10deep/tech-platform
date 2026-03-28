package com.flexiwms.platform.infrastructure.messaging.resources.amq.p2p;

import com.flexiwms.platform.infrastructure.Settings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AMQP2PResourceParseTest {

    private Settings settings;

    @BeforeEach
    void hostLookup() {
        settings = Settings.getInstance();
        settings.setHostLookup(Optional::of);
    }

    @AfterEach
    void resetLookup() {
        settings.setHostLookup(x -> Optional.empty());
    }

    @Test
    void scheme() {
        assertEquals(AMQP2PResource.AMQ_P2P_SCHEME, new AMQP2PResource().getScheme());
    }

    @Test
    void parseQueueHostAndPort() throws URISyntaxException {
        AMQP2PDefinition def = (AMQP2PDefinition) new AMQP2PResource()
                .parse("amq-p2p://localhost:61616/myQueue");
        assertEquals("myQueue", def.getQueue());
        assertEquals("localhost:61616", def.getHostName());
        assertEquals(61616, def.getResolvedPort());
    }

    @Test
    void malformedUriThrows() {
        assertThrows(URISyntaxException.class,
                () -> new AMQP2PResource().parse("amq-p2p://nohostonly"));
    }
}
