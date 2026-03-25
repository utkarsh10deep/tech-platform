package com.flexiwms.platform.infrastructure.utils;

public class IsolationBoundaryTag {

    private final String key;
    private final String value;

    public IsolationBoundaryTag(final String key, final String value) {
        this.key = key;
        this.value = value;
    }

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }
}
