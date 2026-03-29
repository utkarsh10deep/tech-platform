package com.flexiwms.platform.infrastructure.persistence.resources.sql;

public class SQLQueryType {
    public static final String QUERY = "query";
    public static final String UPDATE = "update";
    public static final String INSERT = "insert";

    private SQLQueryType() {
        throw new UnsupportedOperationException("SQLQueryType is a utility class and cannot be instantiated.");
    }
}
