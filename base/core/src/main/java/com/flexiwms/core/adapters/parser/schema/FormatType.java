package com.flexiwms.core.adapters.parser.schema;

public enum FormatType {
    DELIMITED("delimited"),
    JSON("json"),
    XML("xml");

    private final String type;

    FormatType(String formatType) {
        this.type = formatType;
    }

    public static FormatType getFormatType(String name) {
        for (FormatType formatType : values()) {
            if (formatType.type.equals(name)) {
                return formatType;
            }
        }
        throw new IllegalArgumentException(name);
    }
}
