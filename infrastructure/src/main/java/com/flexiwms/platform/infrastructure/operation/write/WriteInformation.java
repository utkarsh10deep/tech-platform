package com.flexiwms.platform.infrastructure.operation.write;

import com.flexiwms.platform.infrastructure.operation.consume.TraceableHeader;

public class WriteInformation extends OperationInformation {
    WriteInformation(final TraceHeaders traceHeaders,
                     final OperationHeaders operationHeaders) {
        super(traceHeaders, operationHeaders);
    }
}
