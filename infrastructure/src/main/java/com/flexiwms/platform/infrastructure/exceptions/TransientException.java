package com.flexiwms.platform.infrastructure.exceptions;

public class TransientException extends RuntimeException {
    public TransientException(String message, Throwable cause) {
        super(message, cause);
    }
    public TransientException(Throwable cause) {
        super(cause);
    }
    public TransientException(String message) {
        super(message);
    }
}
