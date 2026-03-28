package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JMSWriteResultTest {

    @Test
    void getDataAndMetadata() {
        byte[] payload = {1, 2, 3};
        JMSWriteResult r = new JMSWriteResult(payload);
        assertArrayEquals(payload, r.getData());
        assertTrue(r.getMetadata().isEmpty());
    }

    @Test
    void equalsAndHashCodeUseByteContent() {
        JMSWriteResult a = new JMSWriteResult(new byte[]{1});
        JMSWriteResult b = new JMSWriteResult(new byte[]{1});
        JMSWriteResult c = new JMSWriteResult(new byte[]{2});
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
        assertNotEquals(null, a);
        assertNotEquals(a, new Object());
    }

    @Test
    void toStringContainsData() {
        assertTrue(new JMSWriteResult(new byte[]{10, 20}).toString().contains("10"));
    }
}
