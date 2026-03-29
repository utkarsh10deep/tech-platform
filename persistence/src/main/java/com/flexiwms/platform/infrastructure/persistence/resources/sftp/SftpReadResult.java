package com.flexiwms.platform.infrastructure.persistence.resources.sftp;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

import java.util.Optional;

public class SftpReadResult implements ReadResult {

    private final Message result;

    public SftpReadResult(final byte[] data,
                          final TraceHeaders traceHeaders,
                          final OperationHeaders operationHeaders) {
        result = new SftpDocument(data).toMessage(traceHeaders, operationHeaders);
    }

    @Override
    public Optional<Message> getResult() {
        return Optional.ofNullable(result);
    }
}
