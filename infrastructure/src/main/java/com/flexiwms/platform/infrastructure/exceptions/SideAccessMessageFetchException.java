package com.flexiwms.platform.infrastructure.exceptions;

public class SideAccessMessageFetchException extends SideAccessException {
    private static final String MESSAGE_FETCH_ERROR = "Fetching message from message-processor failed. ";
    public SideAccessMessageFetchException(String sourceUri) {
        super(MESSAGE_FETCH_ERROR + "Deadletter source URI: "+ sourceUri);
    }
}
