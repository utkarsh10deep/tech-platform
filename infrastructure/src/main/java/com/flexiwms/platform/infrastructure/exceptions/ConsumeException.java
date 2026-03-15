package com.flexiwms.platform.infrastructure.exceptions;

import java.util.concurrent.CompletionException;

public class ConsumeException extends CompletionException {

    public ConsumeException() {
        super("Exception occurred in the consumption pipeline");
    }

    public ConsumeException(String message) {
        super(message);
    }

    public ConsumeException(Throwable exception) {
        super(exception);
    }

    public ConsumeException(String message, Throwable exception) {
        super(message, exception);
    }
}
