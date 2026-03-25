package com.flexiwms.platform.infrastructure.resources.http;

import java.util.Map;

public class HttpRequestResult {
    private final int code;
    private final Map<String,Object> headers;
    private final byte[] body;

    HttpRequestResult(final int code,
                      final Map<String,Object> headers,
                      final byte[] body) {
        this.code = code;
        this.headers = headers;
        this.body = body;
    }

    int getCode() {
        return code;
    }
    public Map<String, Object> getHeaders() {
        return headers;
    }

    byte[] getBody() {
        return body;
    }

}
