package com.flexiwms.platform.infrastructure.tracing;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.OperationContextPool;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;

public class Tracer {

    private Tracer() {
        throw new IllegalStateException("Utility class");
    }

    public static OperationContext startSpan(String spanId) {
        var ctx = OperationContextPool.create();
        ctx.startSpan(spanId);
        ctx.apply();
        return ctx;
    }

    public static OperationContext followOrStartSpan() {
        var traceId = CorrelationId.getTraceId();

        if (Strings.isNullOrEmpty(traceId)) {
            return startSpan(UUIDUtil.newUUIDWithoutDashes());
        }

        var ctx = OperationContextPool.create();
        var spanId = CorrelationId.getSpanId();
        if (Strings.isNullOrEmpty(spanId)) {
            spanId = UUIDUtil.newUUIDWithoutDashes();
        }

        var parentId = CorrelationId.getParentId();

        ctx.getTraceInfo().setTraceId(traceId);
        ctx.getTraceInfo().setSpanId(spanId);
        ctx.getTraceInfo().setParentId(parentId);
        ctx.apply();

        return ctx;
    }

    public static OperationContext startSpan() {
        var spanId = UUIDUtil.newUUIDWithoutDashes();
        return startSpan(spanId);
    }

    public static OperationContext startSpan(final TraceInfo traceInfo) {
        final var ctx = OperationContextPool.create();
        var traceId = traceInfo.getTraceId();

        if (Strings.isNullOrEmpty(traceId)) {
            traceId = UUIDUtil.newUUIDWithoutDashes();
        }

        ctx.getTraceInfo().setTraceId(traceId);
        ctx.getTraceInfo().setSpanId(traceInfo.getSpanId());
        ctx.getTraceInfo().setParentId(traceInfo.getParentId());
        ctx.apply();

        return ctx;
    }

    public static void startSpanWithNoOperationContext(TraceInfo traceInfo) {
        CorrelationId.set(
                traceInfo.getTraceId(),
                traceInfo.getSpanId(),
                traceInfo.getParentId()
        );
    }
}
