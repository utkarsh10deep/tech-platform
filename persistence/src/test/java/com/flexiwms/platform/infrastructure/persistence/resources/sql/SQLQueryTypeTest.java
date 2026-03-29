package com.flexiwms.platform.infrastructure.persistence.resources.sql;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SQLQueryTypeTest {

    @Test
    void constants() {
        assertEquals("query", SQLQueryType.QUERY);
        assertEquals("insert", SQLQueryType.INSERT);
    }

    @Test
    void privateConstructor_throws() throws Exception {
        Constructor<SQLQueryType> c = SQLQueryType.class.getDeclaredConstructor();
        c.setAccessible(true);
        InvocationTargetException ex = assertThrows(InvocationTargetException.class, c::newInstance);
        assertTrue(ex.getCause() instanceof UnsupportedOperationException);
    }
}
