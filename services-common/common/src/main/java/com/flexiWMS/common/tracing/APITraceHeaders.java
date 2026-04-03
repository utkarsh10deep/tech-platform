package com.flexiWMS.common.tracing;

import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

public class APITraceHeaders implements TraceHeaders {

    private static final String WMT_CORRELATION_ID = "WMT-correlationId";
    private static final String WMT_SPAN_ID = "WMT-messageId";
    private static final String PARENT_ID = "parent-id";

    private APITraceHeaders() {
    }

    private static class LazyHolderAPITraceHeaders {
        static final APITraceHeaders INSTANCE = new APITraceHeaders();
    }

    public static APITraceHeaders getInstance() {
        return LazyHolderAPITraceHeaders.INSTANCE;
    }

    @Override
    public String getTraceIdKey() {
        return WMT_CORRELATION_ID;
    }

    @Override
    public String getSpanIdKey() {
        return WMT_SPAN_ID;
    }

    @Override
    public String getParentIdKey() {
        return PARENT_ID;
    }
}
