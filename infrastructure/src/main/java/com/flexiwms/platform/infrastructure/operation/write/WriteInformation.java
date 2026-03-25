package com.flexiwms.platform.infrastructure.operation.write;

import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.OperationInformation;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

public class WriteInformation extends OperationInformation {
    WriteInformation(final TraceHeaders traceHeaders,
                     final OperationHeaders operationHeaders) {
        super(traceHeaders, operationHeaders);
    }
}
