package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.p2p;

import com.flexiwms.platform.infrastructure.Settings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class IBMMQP2PResourceParseTest {

    private Settings settings;

    @BeforeEach
    void hostLookup() {
        settings = Settings.getInstance();
        settings.setHostLookup(Optional::of);
    }

    @AfterEach
    void reset() {
        settings.setHostLookup(x -> Optional.empty());
    }

    @Test
    void scheme() {
        assertEquals(IBMMQP2PResource.IBMMQ_P2P_SCHEME, new IBMMQP2PResource().getScheme());
    }

    @Test
    void parseFourSegmentPath() throws URISyntaxException {
        IBMMQP2PDefinition def = new IBMMQP2PResource().parse(
                "ibmmq-p2p://localhost:1414/QM1/Q1/SYSTEM.DEFAULT.CHANNEL");
        assertEquals("QM1", def.getQueueManagerName());
        assertEquals("Q1", def.getDestinationName());
        assertEquals("SYSTEM.DEFAULT.CHANNEL", def.getChannel());
        assertEquals(1414, def.getResolvedPort());
    }
}
