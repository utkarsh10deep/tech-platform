package com.flexiwms.platform.infrastructure.persistence.operation.query;


import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.OperationInformation;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

public class QueryInformation extends OperationInformation {

    public QueryInformation(final TraceHeaders traceHeaders,
                            final OperationHeaders operationHeaders) {
        super(traceHeaders, operationHeaders);
    }
}
