package com.flexiwms.platform.infrastructure.exceptions;

import java.util.concurrent.CompletionException;

public class RetriesAbortedException extends CompletionException {
    public RetriesAbortedException(String message, Throwable cause) {
        super(message, cause);
    }
    public RetriesAbortedException(Throwable cause) {
        super(cause);
    }

    public RetriesAbortedException(String message) {
        super(message);
    }

}
