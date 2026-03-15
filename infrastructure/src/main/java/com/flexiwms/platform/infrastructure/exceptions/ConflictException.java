package com.flexiwms.platform.infrastructure.exceptions;

public class ConflictException extends NonTransientException{
    private ConflictReason reason;
    public ConflictException(final ConflictReason reason, final String message, final Throwable cause) {
        super(message, cause);
        setReason(reason);
    }

    public ConflictException(final ConflictReason reason, final Throwable cause) {
        super(cause);
        setReason(reason);
    }

    public ConflictException(final ConflictReason reason, final String message) {
        super(message);
        setReason(reason);
    }

    public ConflictReason getReason() {
        return reason;
    }

    private void setReason(final ConflictReason reason) {
        this.reason = reason;
    }

    public enum ConflictReason {
        ALREADY_EXISTS
    }
}
