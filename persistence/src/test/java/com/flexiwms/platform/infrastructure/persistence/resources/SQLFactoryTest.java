package com.flexiwms.platform.infrastructure.persistence.resources;

import com.flexiwms.platform.infrastructure.persistence.resources.sql.mariadb.MariaDBOperations;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.mssql.MSSQLOperations;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SQLFactoryTest {

    @Test
    void getDbOperations_sqlserver_returnsMssql() {
        assertInstanceOf(MSSQLOperations.class, SQLFactory.getDbOperations(SQLFactory.SQLSERVER));
    }

    @Test
    void getDbOperations_mariadb_returnsMaria() {
        assertInstanceOf(MariaDBOperations.class, SQLFactory.getDbOperations(SQLFactory.MARIADB));
    }

    @Test
    void getDbOperations_h2_usesMssqlAdapter() {
        assertInstanceOf(MSSQLOperations.class, SQLFactory.getDbOperations(SQLFactory.H2));
    }

    @Test
    void getDbOperations_unknown_throws() {
        assertThrows(UnsupportedOperationException.class, () -> SQLFactory.getDbOperations("oracle"));
    }

    @Test
    void getSupportedOperations_containsRegisteredTypes() {
        assertTrue(SQLFactory.getSupportedOperations().contains(SQLFactory.SQLSERVER));
        assertTrue(SQLFactory.getSupportedOperations().contains(SQLFactory.MARIADB));
    }
}
