package com.flexiwms.core.exception;

public class ApplicationException extends Exception {

    private byte[] payload;

    public byte[] getPayload() {
        return payload;
    }

    public ApplicationException(String message, byte[] payload) {
        super(message);
        this.payload = payload;
    }

    public ApplicationException(Throwable cause, byte[] payload) {
        super(cause.getCause().getMessage(), cause.getCause());
        this.payload = payload;
    }

    public ApplicationException setPayload(byte[] payload) {
        this.payload = payload;
        return this;
    }
}
