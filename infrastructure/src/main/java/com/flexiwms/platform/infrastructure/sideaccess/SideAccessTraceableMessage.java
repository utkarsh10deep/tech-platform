package com.flexiwms.platform.infrastructure.sideaccess;

import com.flexiwms.platform.infrastructure.resources.TraceableMessage;

import java.util.HashMap;
import java.util.Map;

public class SideAccessTraceableMessage implements TraceableMessage {

    private final Map<String, Object> headers;

    SideAccessTraceableMessage() {
        this.headers = new HashMap<>();
    }


    @Override
    public void setHeader(String key, Object value) {
        this.headers.put(key, value);
    }

    @Override
    public Map<String, Object> getHeaders() {
        return this.headers;
    }
}
