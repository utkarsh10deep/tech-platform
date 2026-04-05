package com.flexiwms.core.adapters.parser.exception;

public class MetadataReaderException extends MessageException {
    private static final long serialVersionUID = 1L;
    public MetadataReaderException(String message) {
        super(message);
    }
    public MetadataReaderException(String message, Throwable cause) {
        super(message, cause);
    }
    public MetadataReaderException(Throwable cause) {
        super(cause);
    }
}
