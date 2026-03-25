package com.flexiwms.platform.infrastructure.operation.consume;

public class Nack {
    private String status;
    private String reason;
    private Object original;

    public String getStatus() {
        return status;
    }
    public Nack setStatus(String status) {
        this.status = status;
        return this;
    }
    public String getReason() {
        return reason;
    }
    public Nack setReason(String reason) {
        this.reason = reason;
        return this;
    }
    public Object getOriginal() {
        return original;
    }
    public Nack setOriginal(Object original) {
        this.original = original;
        return this;
    }
}
