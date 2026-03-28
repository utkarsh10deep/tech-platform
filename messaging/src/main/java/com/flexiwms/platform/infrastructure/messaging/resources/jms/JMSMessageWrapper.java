package com.flexiwms.platform.infrastructure.messaging.resources.jms;


import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.resources.TraceableMessage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.jms.BytesMessage;
import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.TextMessage;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class JMSMessageWrapper implements TraceableMessage {

    private static final Logger log = LogManager.getLogger(JMSMessageWrapper.class);

    private static final String JMS_CORRELATION_ID = "JMSCorrelationID";
    private static final String JMS_MESSAGE_ID = "JMSMessageID";
    private static final String JMS_TYPE = "JMSType";

    private final Message message;

    protected JMSMessageWrapper(final Message message) {
        this.message = message;
    }

    public Message getMessage() {
        return message;
    }

    @Override
    public void setHeader(final String key, final Object value) {
        try {
            switch (key) {
                case JMS_CORRELATION_ID:
                    message.setJMSCorrelationID((String) value);
                    break;
                case JMS_MESSAGE_ID:
                    message.setJMSMessageID((String) value);
                    break;
                case JMS_TYPE:
                    message.setJMSType((String) value);
                    break;
                default:
                    setMessageObjectProperty(key, value);
                    break;
            }
        } catch (final JMSException ex) {
            log.error("Could not set header key={}", key, ex);
        }
    }

    private void setMessageObjectProperty(String key, Object value) throws JMSException {
        try {
            message.setObjectProperty(key, value);
        } catch (final JMSException e) {
            if (!isLegalJmsPropertyName(key)) {
                log.debug("Could not set header. Illegal JMS property name: {}", key);
            } else {
                throw e;
            }
        }
    }

    static boolean isLegalJmsPropertyName(final String name) {
        if (name == null || name.isEmpty()) {
            return false;
        }
        if (!Character.isJavaIdentifierStart(name.charAt(0))) {
            return false;
        }
        for (int i = 1; i < name.length(); i++) {
            if (!Character.isJavaIdentifierPart(name.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Map<String, Object> getHeaders() {
        final var headers = new HashMap<String, Object>();
        try {
            final Enumeration<?> headerKeys = message.getPropertyNames();
            while (headerKeys.hasMoreElements()) {
                final var key = (String) headerKeys.nextElement();
                filterJMSHeaders(headers, key);
            }

            Optional.ofNullable(message.getJMSCorrelationID())
                    .ifPresent(value -> headers.put(JMS_CORRELATION_ID, value));

            Optional.ofNullable(message.getJMSMessageID())
                    .ifPresent(value -> headers.put(JMS_MESSAGE_ID, value));

            Optional.ofNullable(message.getJMSType())
                    .ifPresent(value -> headers.put(JMS_TYPE, value));

        } catch (final JMSException ex) {
            log.warn("Could not get header keys the mq header");
        }

        return headers;
    }

    private void filterJMSHeaders(HashMap<String, Object> headers, String key) {
        try {
            if (!key.toUpperCase().startsWith("JMS")) {
                headers.put(key, message.getObjectProperty(key));
            }
        } catch (final JMSException e) {
            log.warn("Could not get header key={}", key, e);
        }
    }

    public byte[] readBytes() throws JMSException {
        if (message instanceof BytesMessage) {
            return message.getBody(byte[].class);
        } else if (message instanceof TextMessage) {
            return message.getBody(String.class).getBytes();
        } else {
            log.error("Unsupported JMS message type {}", message.getClass());
            throw new NonTransientException("Unsupported message type");
        }
    }

    public void writeBytes(final byte[] data) throws JMSException {
        if (message instanceof BytesMessage) {
            ((BytesMessage) message).writeBytes(data);
        } else if (message instanceof TextMessage) {
            ((TextMessage) message).setText(new String(data));
        } else {
            log.error("Unsupported JMS message type {}", message.getClass());
            throw new NonTransientException("Unsupported message type");
        }
    }
}
