package com.flexiwms.platform.infrastructure.operation;

import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

/**
 * Class that represent the additional information needed by operations.
 * It holds information like the headers that represent tracing or operation keys, etc.
 */
public abstract class OperationInformation {

    private final TraceHeaders traceHeaders;
    private final OperationHeaders operationHeaders;

    /**
     * This constructor is solely added to avoid serialization issues.
     * Do not use this for general cases.
     * Use {@link #OperationInformation(TraceHeaders, OperationHeaders)} instead.
     */
    protected OperationInformation() {
        this.traceHeaders = null;
        this.operationHeaders = null;
    }

    protected OperationInformation(final TraceHeaders traceHeaders,
                                   final OperationHeaders operationHeaders) {
        this.traceHeaders = traceHeaders;
        this.operationHeaders = operationHeaders;
    }

    public TraceHeaders getTraceHeaders() {
        return traceHeaders;
    }

    public OperationHeaders getOperationHeaders() {
        return operationHeaders;
    }
}
