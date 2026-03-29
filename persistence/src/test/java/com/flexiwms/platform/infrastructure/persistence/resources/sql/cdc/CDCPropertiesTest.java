package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc;

import io.debezium.connector.sqlserver.Lsn;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CDCPropertiesTest {

    @Test
    void accessors_roundTrip() {
        Lsn lsn = Lsn.valueOf("00000000000000000001");
        CDCProperties p = new CDCProperties(7L, lsn);
        assertEquals(7L, p.getLocalOffset());
        assertEquals(lsn, p.getChangeLsn());

        p.setLocalOffset(8L);
        Lsn lsn2 = Lsn.valueOf("00000000000000000002");
        p.setChangeLsn(lsn2);
        assertEquals(8L, p.getLocalOffset());
        assertEquals(lsn2, p.getChangeLsn());
    }

    @Test
    void defaultConstructor() {
        CDCProperties p = new CDCProperties();
        assertNull(p.getLocalOffset());
        assertNull(p.getChangeLsn());
    }
}
