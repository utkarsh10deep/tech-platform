package com.flexiwms.platform.infrastructure.operation.headers;

import com.flexiwms.platform.infrastructure.operation.OperationHeaders;

public class PlatformOperationHeaders implements OperationHeaders {
    public static final String NAME = "PLATFORM";
    private static final String OPERATION_NAME = "operationName";
    private static final String HOST_NAME = "hostName";
    private static final String PRODUCER_NAME = "producerName";
    private static final String TIMESTAMP = "timestamp";

    private static final PlatformOperationHeaders instance = new PlatformOperationHeaders();

    private PlatformOperationHeaders() {}

    public static PlatformOperationHeaders getInstance() {
        return instance;
    }
    public String getOperationNameKey() {
        return OPERATION_NAME;
    }
    public String getHostNameKey() {
        return HOST_NAME;
    }
    public String getProducerNameKey() {
        return PRODUCER_NAME;
    }
    public String getTimestampKey() {
        return TIMESTAMP;
    }

}
