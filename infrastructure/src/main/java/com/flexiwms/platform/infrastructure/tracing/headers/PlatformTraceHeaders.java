package com.flexiwms.platform.infrastructure.tracing.headers;

import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

public class PlatformTraceHeaders implements TraceHeaders {

    public static final String NAME = "PLATFORM";

    private static final String TRACE_ID = "correlationId";
    private static final String SPAN_ID = "messageId";
    private static final String PARENT_ID = "parentId";

    private static final PlatformTraceHeaders instance = new PlatformTraceHeaders();

    private PlatformTraceHeaders() {}

    public static PlatformTraceHeaders getInstance() {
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
