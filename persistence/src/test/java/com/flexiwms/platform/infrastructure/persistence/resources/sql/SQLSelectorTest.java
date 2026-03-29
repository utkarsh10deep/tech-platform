package com.flexiwms.platform.infrastructure.persistence.resources.sql;

import com.flexiwms.platform.infrastructure.selector.Operator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SQLSelectorTest {

    @Test
    void decode_replacesEncodedOperatorsWithSql() {
        String encoded = "col" + Operator.EQUALS.getValue() + "1";
        SQLSelector s = new SQLSelector(encoded);
        assertEquals("col = 1", s.getDecoded().trim());
    }

    @Test
    void emptyEncoded_yieldsNullDecoded() {
        SQLSelector s = new SQLSelector("");
        assertNull(s.getDecoded());
    }

    @Test
    void containsOperator_throws() {
        String encoded = "x" + Operator.CONTAINS.getValue() + "y";
        assertThrows(UnsupportedOperationException.class, () -> new SQLSelector(encoded));
    }

    @Test
    void toString_returnsDecoded() {
        SQLSelector s = new SQLSelector("a" + Operator.AND.getValue() + "b");
        assertEquals(s.getDecoded(), s.toString());
    }
}
