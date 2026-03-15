package com.flexiwms.platform.infrastructure.exceptions;

public class SideAccessException extends RuntimeException {
    private static final String SIDE_ACCESS_PREFIX = "Side Access Exception. ";
    public SideAccessException(String message) {
        super(SIDE_ACCESS_PREFIX + message);
    }
}
