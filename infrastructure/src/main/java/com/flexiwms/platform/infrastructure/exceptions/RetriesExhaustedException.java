package com.flexiwms.platform.infrastructure.exceptions;

import java.util.concurrent.CompletionException;

public class RetriesExhaustedException extends CompletionException {
    public RetriesExhaustedException(String message, Throwable cause) {
        super(message, cause);
    }
    public RetriesExhaustedException(Throwable cause) {
        super(cause);
    }
    public RetriesExhaustedException(String message) {
        super(message);
    }

}
