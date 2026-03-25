package com.flexiwms.platform.infrastructure.tracing.headers;


import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

public class ZipkinB3TraceHeaders implements TraceHeaders {

    public static final String NAME = "ZIPKIN";

    private static final String TRACE_ID = "TraceId";
    private static final String SPAN_ID = "SpanId";
    private static final String PARENT_ID = "ParentId";

    private static final ZipkinB3TraceHeaders instance = new ZipkinB3TraceHeaders();

    private ZipkinB3TraceHeaders() {}

    public static ZipkinB3TraceHeaders getInstance() {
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
