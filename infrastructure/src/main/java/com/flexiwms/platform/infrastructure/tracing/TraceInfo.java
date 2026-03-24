package com.flexiwms.platform.infrastructure.tracing;

import org.apache.logging.log4j.util.Strings;

public final class TraceInfo {

    private String traceId;
    private String spanId;
    private String parentId;

    public TraceInfo() {
        this.reset();
    }

    public String getTraceId() {
        return traceId;
    }

    public TraceInfo setTraceId(final String traceId) {
        this.traceId = traceId == null ? "" : traceId;
        return this;
    }

    public String getSpanId() {
        return spanId;
    }

    public TraceInfo setSpanId(final String spanId) {
        this.spanId = spanId == null ? "" : spanId;
        return this;
    }

    public String getParentId() {
        return parentId;
    }

    public TraceInfo setParentId(final String parentId) {
        this.parentId = parentId == null ? "" : parentId;
        return this;
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder("TraceInfo{");
        sb.append("traceId=").append(traceId).append('\'');
        sb.append(", spanId=").append(spanId).append('\'');
        sb.append(", parentId=").append(parentId).append('\'');
        sb.append('}');
        return sb.toString();
    }

    public void reset() {
        this.traceId = "";
        this.spanId = "";
        this.parentId = "";
    }

    public boolean isEmpty() {
        return Strings.isNotEmpty(spanId)
                && Strings.isNotEmpty(traceId)
                && Strings.isNotEmpty(parentId);
    }
}
