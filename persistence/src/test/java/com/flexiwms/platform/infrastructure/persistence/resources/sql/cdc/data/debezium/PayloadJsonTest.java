package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PayloadJsonTest {

    @Test
    void payload_deserializesOpWithFallback() throws Exception {
        String json = "{\"op\":\"NOT_VALID\",\"before\":null,\"after\":null}";
        ObjectMapper om = new ObjectMapper();
        Payload p = om.readValue(json, Payload.class);
        assertEquals(OperationType.UNKNOWN, p.getOp());
    }

    @Test
    void payload_validOp() throws Exception {
        String json = "{\"op\":\"U\"}";
        Payload p = new ObjectMapper().readValue(json, Payload.class);
        assertEquals(OperationType.U, p.getOp());
    }
}
