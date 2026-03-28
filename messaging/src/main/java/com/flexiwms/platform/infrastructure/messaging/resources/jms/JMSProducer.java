package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import javax.jms.MessageProducer;
import java.util.concurrent.atomic.AtomicBoolean;

public class JMSProducer {

    private final MessageProducer messageProducer;
    private final AtomicBoolean sync;

    public JMSProducer(final MessageProducer messageProducer) {
        this.messageProducer = messageProducer;
        this.sync = new AtomicBoolean(false);
    }

    public MessageProducer getMessageProducer() {
        return messageProducer;
    }

    public AtomicBoolean getSync() {
        return sync;
    }
}
