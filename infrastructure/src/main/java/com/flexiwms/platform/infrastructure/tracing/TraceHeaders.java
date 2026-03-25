package com.flexiwms.platform.infrastructure.tracing;

public interface TraceHeaders {
    String getParentIdKey();
    String getTraceIdKey();
    String getSpanIdKey();
}
