package com.flexiwms.platform.infrastructure.exceptions;

public class PipelineNotFoundException extends RuntimeException {
    private static final String CONSUMER_NOT_FOUND_ERROR = "Failed to resolve pipeline (consumer) name: ";

    public PipelineNotFoundException(final String consumerName) {
        super(CONSUMER_NOT_FOUND_ERROR + consumerName);
    }
}
