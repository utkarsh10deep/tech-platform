package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class CTRecordTest {

    @Test
    void jsonRoundTrip() throws Exception {
        String json = "{\"__$start_lsn\":\"AA\",\"__$seqval\":\"BB\",\"__$command_id\":\"3\"}";
        ObjectMapper om = new ObjectMapper();
        CTRecord r = om.readValue(json, CTRecord.class);
        assertEquals("AA", r.getStartLsn());
        assertEquals("BB", r.getEqval());
        assertEquals("3", r.getCommandId());
    }

    @Test
    void equalsAndHashCode() {
        CTRecord a = new CTRecord();
        a.setStartLsn("s");
        a.setEqval("e");
        a.setCommandId("c");
        CTRecord b = new CTRecord();
        b.setStartLsn("s");
        b.setEqval("e");
        b.setCommandId("c");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        b.setCommandId("x");
        assertNotEquals(a, b);
    }
}
