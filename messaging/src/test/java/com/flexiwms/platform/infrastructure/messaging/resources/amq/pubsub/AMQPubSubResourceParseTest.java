package com.flexiwms.platform.infrastructure.messaging.resources.amq.pubsub;

import com.flexiwms.platform.infrastructure.Settings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AMQPubSubResourceParseTest {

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
        assertEquals(AMQPubSubResource.AMQ_PUB_SUB_SCHEME, new AMQPubSubResource().getScheme());
    }

    @Test
    void parseTopicAndHost() throws URISyntaxException {
        AMQPubSubDefinition def = (AMQPubSubDefinition) new AMQPubSubResource()
                .parse("amq-ps://localhost:61616/events");
        assertEquals("events", def.getDestinationName());
        assertEquals(61616, def.getResolvedPort());
    }
}
