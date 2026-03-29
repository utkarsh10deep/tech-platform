package com.flexiwms.platform.infrastructure.persistence.resources.sql;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SQLWriteResultTest {

    @Test
    void getDataAndMetadata() {
        byte[] payload = {9, 8, 7};
        SQLWriteResult w = new SQLWriteResult(payload);
        assertArrayEquals(payload, w.getData());
        assertTrue(w.getMetadata().isEmpty());
    }
}
