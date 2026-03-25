package com.flexiwms.platform.infrastructure.operation.read;

import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.OperationInformation;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

public class ReadInformation extends OperationInformation {
    ReadInformation(final TraceHeaders traceHeaders,
                    final OperationHeaders operationHeaders) {
        super(traceHeaders, operationHeaders);
    }
}
