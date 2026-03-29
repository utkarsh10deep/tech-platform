package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OperationTypeAndDeserializerTest {

    @Test
    void operationType_knownValues() {
        assertEquals("Create", OperationType.C.getOperation());
        assertEquals(OperationType.UNKNOWN, OperationType.fallbackValue());
    }

    @Test
    void deserializer_invalidEnumString_fallsBackToUnknown() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        SimpleModule m = new SimpleModule();
        m.addDeserializer(OperationType.class, new OperationTypeDeserializer());
        mapper.registerModule(m);
        OperationType t = mapper.readValue("\"NOT_AN_OP\"", OperationType.class);
        assertEquals(OperationType.UNKNOWN, t);
    }

    @Test
    void deserializer_validEnumString_parses() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        SimpleModule mod = new SimpleModule();
        mod.addDeserializer(OperationType.class, new OperationTypeDeserializer());
        mapper.registerModule(mod);
        assertEquals(OperationType.U, mapper.readValue("\"U\"", OperationType.class));
    }
}
