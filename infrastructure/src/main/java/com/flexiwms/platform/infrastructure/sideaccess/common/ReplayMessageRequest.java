package com.flexiwms.platform.infrastructure.sideaccess.common;

public class ReplayMessageRequest {
    String sourceUri;
    String operationId;

    public String getSourceUri() {
        return sourceUri;
    }

    public void setSourceUri(String sourceUri) {
        this.sourceUri = sourceUri;
    }

    public void setOperationId(String operationId) {
        this.operationId = operationId;
    }

    public String getOperationId() {
        return operationId;
    }


}
