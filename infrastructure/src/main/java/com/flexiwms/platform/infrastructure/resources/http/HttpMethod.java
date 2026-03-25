package com.flexiwms.platform.infrastructure.resources.http;

import java.util.HashMap;
import java.util.Map;

public enum HttpMethod {

    GET, HEAD, POST, PUT, PATCH, DELETE, OPTIONS, TRACE, NOT_DEFINED;

    private static final Map<String, HttpMethod> mappings = new HashMap<>(9);

    static {
        for (HttpMethod httpMethod : values()) {
            mappings.put(httpMethod.name(), httpMethod);
        }
    }

    public static HttpMethod resolve(String method) {
        return (method != null ? mappings.get(method.toUpperCase()) : null);
    }

    public boolean matches(String method) {
        return (this == resolve(method.toUpperCase()));
    }
}
