package com.flexiwms.platform.infrastructure.selector;

public class InvalidSelectorException extends Throwable {
    private final String message;

    public InvalidSelectorException(final String message) {
        this.message = message;
    }
    @Override
    public String getMessage() {
        return this.message;
    }
}
