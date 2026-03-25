package com.flexiwms.platform.infrastructure.operation;


import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

import static com.google.common.base.Preconditions.checkNotNull;

public abstract class OperationProperties {

    private final String name;
    private final TraceHeaders traceHeaders;
    private final OperationHeaders operationHeaders;

    protected OperationProperties() {
        this.name = null;
        this.traceHeaders = null;
        this.operationHeaders = null;
    }

    protected OperationProperties(final String name,
                                  final TraceHeaders traceHeaders,
                                  final OperationHeaders operationHeaders) {

        checkNotNull(name);
        checkNotNull(traceHeaders);
        checkNotNull(operationHeaders);

        this.name = name;
        this.traceHeaders = traceHeaders;
        this.operationHeaders = operationHeaders;
    }

    public String getName() {
        return name;
    }

    public TraceHeaders getTraceHeaders() {
        return traceHeaders;
    }

    public OperationHeaders getOperationHeaders() {
        return operationHeaders;
    }
}
