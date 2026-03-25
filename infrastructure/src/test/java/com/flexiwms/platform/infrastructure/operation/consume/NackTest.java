package com.flexiwms.platform.infrastructure.operation.consume;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class NackTest {

    @Test
    void fluentSetters() {
        Object payload = new byte[] {1, 2};
        Nack n = new Nack()
                .setStatus("500")
                .setReason("bad")
                .setOriginal(payload);
        assertEquals("500", n.getStatus());
        assertEquals("bad", n.getReason());
        assertSame(payload, n.getOriginal());
    }
}
