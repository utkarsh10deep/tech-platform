package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.pubsub;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IBMMQPubSubResourceParseTest {

    @Test
    void scheme() {
        assertEquals("ibmmq-ps", new IBMMQPubSubResource().getScheme());
    }
}
