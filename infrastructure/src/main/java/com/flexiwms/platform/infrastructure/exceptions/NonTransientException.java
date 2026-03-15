package com.flexiwms.platform.infrastructure.exceptions;

public class NonTransientException extends RuntimeException {

    private byte[] error;

    public NonTransientException(String message, Throwable cause) {
        super(message, cause);
    }

    public NonTransientException(Throwable cause) {
        super(cause);
    }

    public NonTransientException(String message) {
        super(message);
    }

    public NonTransientException(String message, byte[] error) {
        super(message);
        this.error = error;
    }

    public byte[] getError() {
        return error;
    }
}
