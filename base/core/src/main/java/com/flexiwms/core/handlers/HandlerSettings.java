package com.flexiwms.core.handlers;

public class HandlerSettings {

    private final String source;
    private final String sink;
    private final String sourceAdapter;
    private final String sinkAdapter;

    public HandlerSettings(String source, String sink, String sourceAdapter, String sinkAdapter) {
        this.source = source;
        this.sink = sink;
        this.sourceAdapter = sourceAdapter;
        this.sinkAdapter = sinkAdapter;
    }

    public String getSink() {
        return sink;
    }

    public String getSourceAdapter() {
        return sourceAdapter;
    }

    public String getSinkAdapter() {
        return sinkAdapter;
    }

    public String getSource() {
        return source;
    }
}
