package com.flexiwms.platform.infrastructure.exceptions;

public class SideAccessMessageExecutionException extends SideAccessException{
    private static final String MESSAGE_FETCH_ERROR = "Message execution failed. ";
    public SideAccessMessageExecutionException(String sourceUri, String pipeline, String message) {
        super(MESSAGE_FETCH_ERROR + "pipeline: " + pipeline + ", sourceUri: " + sourceUri + ", Error message: " + message);
    }
}
