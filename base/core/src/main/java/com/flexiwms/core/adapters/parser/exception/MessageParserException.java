package com.flexiwms.core.adapters.parser.exception;

public class MessageParserException extends MessageException {
    private static final long serialVersionUID = 1L;
    public MessageParserException(String message) {
        super(message);
    }
    public MessageParserException(String message, Throwable cause) {
        super(message, cause);
    }
    public MessageParserException(Throwable cause) {
        super(cause);
    }
}
