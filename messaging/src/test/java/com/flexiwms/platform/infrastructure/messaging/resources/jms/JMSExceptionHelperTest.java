package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import com.flexiwms.platform.infrastructure.exceptions.TransientException;
import org.junit.jupiter.api.Test;

import javax.jms.JMSException;

import static org.junit.jupiter.api.Assertions.*;

class JMSExceptionHelperTest {

    @Test
    void wrapsJmsExceptionAsTransient() {
        JMSException ex = new JMSException("fail");
        RuntimeException r = JMSExceptionHelper.getException(ex);
        assertInstanceOf(TransientException.class, r);
        assertSame(ex, r.getCause());
    }

    @Test
    void withIdentifierStillWrapsCause() {
        JMSException ex = new JMSException("x");
        RuntimeException r = JMSExceptionHelper.getException(ex, "id-1");
        assertInstanceOf(TransientException.class, r);
        assertSame(ex, r.getCause());
    }
}
