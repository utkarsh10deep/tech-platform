package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import com.flexiwms.platform.infrastructure.exceptions.TransientException;

import javax.jms.JMSException;

public class JMSExceptionHelper {

    private JMSExceptionHelper() {
        throw new UnsupportedOperationException("Static member Utility class, can't be instantiated");
    }

    public static RuntimeException getException(final JMSException ex) {
        return new TransientException(ex);
    }

    public static RuntimeException getException(final JMSException ex, final String identifier) {
        return new TransientException(ex);
    }
}
