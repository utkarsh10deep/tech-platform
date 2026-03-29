package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

public enum OperationType {

    C("Create"),
    U("Update"),
    D("Delete"),
    UNKNOWN("Unknown");

    private final String operation;

    OperationType(String operation) {
        this.operation = operation;
    }

    public String getOperation() {
        return this.operation;
    }

    public static OperationType fallbackValue() {
        return UNKNOWN;
    }
}
