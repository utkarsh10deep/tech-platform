package com.flexiwms.platform.infrastructure.tracing;

import com.flexiwms.platform.infrastructure.tracing.headers.PlatformTraceHeaders;
import org.apache.logging.log4j.ThreadContext;

import java.util.Map;

public class CorrelationId {

    private static final PlatformTraceHeaders TRACE_HEADERS = PlatformTraceHeaders.getInstance();

    private CorrelationId() {}

    private static TraceHeaders getTraceHeaders() {
        return TRACE_HEADERS;
    }

    public static String getTraceId() {
        return ThreadContext.get(getTraceHeaders().getTraceIdKey());
    }

    public static String getSpanId() {
        return ThreadContext.get(getTraceHeaders().getSpanIdKey());
    }

    public static String getParentId() {
        return ThreadContext.get(getTraceHeaders().getParentIdKey());
    }

    public static void set(String traceId, String spanId, String parentId) {
        ThreadContext.put(getTraceHeaders().getTraceIdKey(), traceId);
        ThreadContext.put(getTraceHeaders().getSpanIdKey(), spanId);
        ThreadContext.put(getTraceHeaders().getParentIdKey(), parentId);
    }

    public static void setAdditional(final Map<String, String> additional) {
        additional.forEach(ThreadContext::put);
    }

    public static void clear() {
        ThreadContext.clearAll();
    }

    public static String convertToString() {
        final StringBuilder sb = new StringBuilder("CorrelationId{");
        sb.append("thread-id: ").append(Thread.currentThread().getId());
        sb.append(", context-values: ").append(ThreadContext.getContext().values());
        sb.append(", traceId=").append(ThreadContext.get(getTraceHeaders().getTraceIdKey()));
        sb.append(", spanId=").append(ThreadContext.get(getTraceHeaders().getSpanIdKey()));
        sb.append(", parentId=").append(ThreadContext.get(getTraceHeaders().getParentIdKey()));
        sb.append('}');
        return sb.toString();
    }
}
