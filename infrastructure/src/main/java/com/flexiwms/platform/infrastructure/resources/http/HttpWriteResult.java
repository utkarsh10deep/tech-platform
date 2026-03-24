package com.flexiwms.platform.infrastructure.resources.http;

import com.flexiwms.platform.infrastructure.operation.write.WriteResult;

import java.util.Map;

public class HttpWriteResult implements WriteResult {
    private final HttpRequestResult requestResult;

    HttpWriteResult(final HttpRequestResult requestResult) {
        this.requestResult = requestResult;
    }

    @Override
    public byte[] getData() {
        return requestResult.getBody();
    }

    @Override
    public Map<String, Object> getMetadata() {
        return requestResult.getHeaders();
    }
}
