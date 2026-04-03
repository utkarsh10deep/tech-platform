package com.flexiwms.core.utils;

import java.util.List;

public class ValidationException extends RuntimeException {

    private final List<String> exceptionMessages;

    public ValidationException(List<String> exceptionMessages) {
        super("{" + String.join("|", exceptionMessages) + "}");
        this.exceptionMessages = exceptionMessages;
    }

    public List<String> getExceptionMessages() {
        return exceptionMessages;
    }

    @Override
    public String toString() {
        return "{" + String.join("|", exceptionMessages) + "}";
    }
}
