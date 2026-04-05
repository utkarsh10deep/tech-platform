package com.flexiwms.core.adapters.parser.exception;

public class MessageProcessorException extends MessageException {
    private static final long serialVersionUID = 1L;
    public MessageProcessorException(String message) {
        super(message);
    }
    public MessageProcessorException(String message, Throwable cause) {
        super(message, cause);
    }
    public MessageProcessorException(Throwable cause) {
        super(cause);
    }
}
