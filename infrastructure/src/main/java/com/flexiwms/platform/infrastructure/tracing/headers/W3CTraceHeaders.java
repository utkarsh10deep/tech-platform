package com.flexiwms.platform.infrastructure.tracing.headers;


import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

public class W3CTraceHeaders implements TraceHeaders {

    public static final String NAME = "W3C";

    private static final String TRACE_ID = "trace-id";
    private static final String SPAN_ID = "span-id";
    private static final String PARENT_ID = "parent-id";

    private static final W3CTraceHeaders instance = new W3CTraceHeaders();

    private W3CTraceHeaders() {}

    public static W3CTraceHeaders getInstance() {
        return instance;
    }

    @Override
    public String getTraceIdKey() {
        return TRACE_ID;
    }

    @Override
    public String getSpanIdKey() {
        return SPAN_ID;
    }

    @Override
    public String getParentIdKey() {
        return PARENT_ID;
    }
}