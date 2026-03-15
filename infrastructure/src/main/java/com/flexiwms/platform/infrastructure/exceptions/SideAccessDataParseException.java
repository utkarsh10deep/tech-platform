package com.flexiwms.platform.infrastructure.exceptions;

public class SideAccessDataParseException extends SideAccessException{
    private static final String DATA_PARSE_ERROR = "Data parse exception. ";
    public SideAccessDataParseException(String message) {
        super(DATA_PARSE_ERROR + message);
    }
}
