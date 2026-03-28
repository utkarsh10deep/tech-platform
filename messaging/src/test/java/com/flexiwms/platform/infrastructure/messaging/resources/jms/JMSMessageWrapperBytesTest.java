package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import org.junit.jupiter.api.Test;

import javax.jms.BytesMessage;
import javax.jms.JMSException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JMSMessageWrapperBytesTest {

    @Test
    void readBytesFromBytesMessage() throws JMSException {
        BytesMessage bm = mock(BytesMessage.class);
        byte[] data = {9, 8};
        when(bm.getBody(byte[].class)).thenReturn(data);

        JMSMessageWrapper w = new JMSMessageWrapper(bm);
        assertArrayEquals(data, w.readBytes());
    }
}
