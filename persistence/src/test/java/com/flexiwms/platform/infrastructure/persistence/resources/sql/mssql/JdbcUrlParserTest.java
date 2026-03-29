package com.flexiwms.platform.infrastructure.persistence.resources.sql.mssql;

import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.net.URISyntaxException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JdbcUrlParserTest {

    @Test
    void parse_extractsHostPortAndSemicolonProperties() throws URISyntaxException {
        String jdbc = "jdbc:sqlserver://db.example.com:1433;database=mydb;user=sa;password=secret";
        Map<String, String> m = JdbcUrlParser.parse(jdbc);
        assertEquals("db.example.com", m.get(JdbcUrlParser.HOST));
        assertEquals("1433", m.get(JdbcUrlParser.PORT));
        assertEquals("mydb", m.get("database"));
        assertEquals("sa", m.get("user"));
        assertEquals("secret", m.get("password"));
    }

    @Test
    void parse_invalidJdbcPrefix_throws() {
        assertThrows(StringIndexOutOfBoundsException.class, () -> JdbcUrlParser.parse("bad"));
    }

    @Test
    void constructor_throws() throws Exception {
        var c = JdbcUrlParser.class.getDeclaredConstructor();
        c.setAccessible(true);
        Exception ex = assertThrows(Exception.class, c::newInstance);
        assertInstanceOf(InvocationTargetException.class, ex);
        assertInstanceOf(UnsupportedOperationException.class, ((InvocationTargetException) ex).getCause());
    }
}
