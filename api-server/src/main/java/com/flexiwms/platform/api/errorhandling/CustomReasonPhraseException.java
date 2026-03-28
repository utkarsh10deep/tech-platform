package com.flexiwms.platform.api.errorhandling;

public class CustomReasonPhraseException extends Exception {

    private static final long serialVersionUID = -2715828745435129051L;

    private final int businessCode;

    public CustomReasonPhraseException(int businessCode, String message) {
        super(message);
        this.businessCode = businessCode;
    }

    public int getBusinessCode() {
        return businessCode;
    }
}
