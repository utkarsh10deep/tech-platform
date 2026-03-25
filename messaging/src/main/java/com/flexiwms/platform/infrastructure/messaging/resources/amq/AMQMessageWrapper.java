package com.flexiwms.platform.infrastructure.messaging.resources.amq;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSMessageWrapper;
import org.apache.activemq.command.ActiveMQBytesMessage;
import org.apache.activemq.command.ActiveMQTextMessage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.jms.JMSException;
import javax.jms.Message;

public class AMQMessageWrapper extends JMSMessageWrapper {

    private static final Logger log = LogManager.getLogger(AMQMessageWrapper.class);

    public AMQMessageWrapper(final Message message) {
        super(message);
    }

    @Override
    public byte[] readBytes() throws JMSException {
        final var message = getMessage();
        if (message instanceof ActiveMQBytesMessage) {
            return ((ActiveMQBytesMessage) message).getContent().getData();
        } else if (message instanceof ActiveMQTextMessage) {
            return ((ActiveMQTextMessage) message).getText().getBytes();
        } else {
            log.error("Unsupported AMQ message type {}", message.getClass());
            throw new NonTransientException("Unsupported message type");
        }
    }
}
