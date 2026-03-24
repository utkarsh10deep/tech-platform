package com.flexiwms.platform.infrastructure.resources.http;

import com.flexiwms.platform.infrastructure.resources.TraceableMessage;

import java.util.HashMap;
import java.util.Map;

public class HttpTraceableMessage implements TraceableMessage {
    private final Map<String, Object> headers;

    HttpTraceableMessage() {
        this.headers = new HashMap<>();
    }

    @Override
    public void setHeader(String key, Object value) {
        headers.put(key, value);
    }

    @Override
    public Map<String, Object> getHeaders() {
        return this.headers;
    }
}
