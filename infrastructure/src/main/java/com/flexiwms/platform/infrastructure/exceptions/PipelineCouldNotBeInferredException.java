package com.flexiwms.platform.infrastructure.exceptions;

public class PipelineCouldNotBeInferredException extends Exception{
    private final static String EXCEPTION_PREFIX = "Pipeline could not be inferred. ";
    public PipelineCouldNotBeInferredException() {
        super(EXCEPTION_PREFIX);
    }
}
