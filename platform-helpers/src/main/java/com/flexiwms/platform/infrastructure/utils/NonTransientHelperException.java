package com.flexiwms.platform.infrastructure.utils;

public class NonTransientHelperException extends RuntimeException {

    public NonTransientHelperException(final String message) {
        super(message);
    }

    public NonTransientHelperException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
