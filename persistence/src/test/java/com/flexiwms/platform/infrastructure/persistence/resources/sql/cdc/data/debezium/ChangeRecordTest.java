package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ChangeRecordTest {

    @Test
    void equalsAndHashCode() {
        ChangeRecord a = new ChangeRecord();
        a.setSchema(JsonNodeFactory.instance.objectNode().put("k", 1));
        ChangeRecord b = new ChangeRecord();
        b.setSchema(JsonNodeFactory.instance.objectNode().put("k", 1));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        b.setPayload(new Payload());
        assertNotEquals(a, b);
    }
}
