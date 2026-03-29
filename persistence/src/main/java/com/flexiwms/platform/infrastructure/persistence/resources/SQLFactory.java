package com.flexiwms.platform.infrastructure.persistence.resources;


import com.flexiwms.platform.infrastructure.persistence.resources.sql.mariadb.MariaDBOperations;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.mssql.MSSQLOperations;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.Set;

public class SQLFactory {

    private static final Logger logger = LogManager.getLogger(SQLFactory.class);
    private static final HashMap<String, SQLDBOperations> dbMap = new HashMap<>();

    public static final String SQLSERVER = "sqlserver";
    public static final String MARIADB = "mariadb";
    public static final String H2 = "h2";

    static {
        dbMap.put(SQLSERVER, new MSSQLOperations());
        dbMap.put(MARIADB, new MariaDBOperations());
        dbMap.put(H2, new MSSQLOperations());
    }

    public static SQLDBOperations getDbOperations(String type) {
        if (!dbMap.containsKey(type)) {
            String errorMessage = "Given database not supported: " + type;
            logger.error(errorMessage);
            throw new UnsupportedOperationException(errorMessage);
        }
        return dbMap.get(type);
    }

    public static Set<String> getSupportedOperations() {
        return dbMap.keySet();
    }
}
