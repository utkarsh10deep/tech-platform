package com.flexiwms.platform.infrastructure.persistence.resources.sftp;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationHeaders;
import com.flexiwms.platform.infrastructure.resources.TraceableMessage;
import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static com.flexiwms.platform.infrastructure.utils.DateTimeUtil.getUtcNow;

public class SftpDocument implements TraceableMessage {

    private final byte[] data;
    private final Map<String, Object> metadata = new HashMap<>();

    public SftpDocument(final byte[] data) {
        this.data = data;
    }

    public byte[] getData() {
        return data;
    }

    @Override
    public void setHeader(String key, Object value) {
        metadata.put(key, value);
    }

    @Override
    public Map<String, Object> getHeaders() {
        return this.metadata;
    }

    protected Message toMessage(final TraceHeaders traceHeaders,
                                final OperationHeaders operationHeaders) {

        var message = new Message()
                .setName("")
                .setData(this.data)
                .setTimestamp(getUtcNow());

        addHeadersIntoMessage(message, traceHeaders, operationHeaders, Collections.emptyMap());
        return message;
    }
}
