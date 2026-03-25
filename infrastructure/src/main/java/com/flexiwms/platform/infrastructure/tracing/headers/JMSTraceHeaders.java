package com.flexiwms.platform.infrastructure.tracing.headers;


import com.flexiwms.platform.infrastructure.tracing.TraceHeaders;

public class JMSTraceHeaders implements TraceHeaders {

    public static final String NAME = "JMS";

    private static final String TRACE_ID = "JMSCorrelationID";
    private static final String SPAN_ID = "JMSMessageID";
    private static final String PARENT_ID = "parentId";

    private static final JMSTraceHeaders instance = new JMSTraceHeaders();

    private JMSTraceHeaders() {}

    public static JMSTraceHeaders getInstance() {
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
