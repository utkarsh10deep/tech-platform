package com.flexiwms.core.adapters.decorator;

public class FieldDecoratorException extends RuntimeException {
    public FieldDecoratorException(String message) {
        super(message);
    }
    public FieldDecoratorException(String message, Throwable cause) {
        super(message, cause);
    }
    public FieldDecoratorException(Throwable cause) {
        super(cause);
    }
}
