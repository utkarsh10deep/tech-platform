package com.flexiwms.platform.infrastructure.exceptions;

public class UriParseException extends RuntimeException{
    private static final String URI_PARSE_ERROR = "Failed to parse the given uri ";
    public UriParseException(String uri) {
        super(URI_PARSE_ERROR + uri);
    }

}
