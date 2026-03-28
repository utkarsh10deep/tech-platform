package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IBMMQWriteResultTest {

    @Test
    void getDataAndMetadata() {
        byte[] payload = "hello".getBytes();
        IBMMQWriteResult r = new IBMMQWriteResult(payload);
        assertArrayEquals(payload, r.getData());
        assertTrue(r.getMetadata().isEmpty());
    }

    @Test
    void equalsBasedOnBytes() {
        IBMMQWriteResult a = new IBMMQWriteResult(new byte[]{1});
        IBMMQWriteResult b = new IBMMQWriteResult(new byte[]{1});
        assertEquals(a, b);
        assertNotEquals(a, new IBMMQWriteResult(new byte[]{2}));
    }
}
