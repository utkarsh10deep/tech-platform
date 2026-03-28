package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import org.junit.jupiter.api.Test;

import javax.jms.MessageProducer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

class JMSProducerTest {

    @Test
    void exposesProducerAndSyncFlag() {
        MessageProducer mp = mock(MessageProducer.class);
        JMSProducer p = new JMSProducer(mp);
        assertSame(mp, p.getMessageProducer());
        assertFalse(p.getSync().get());
    }
}
