package com.flexiwms.platform.infrastructure.sideaccess;

public class ReplayToPipelineRequest {

    private String sourceUri;
    private String pipelineName;

    public String getSourceUri() {
        return sourceUri;
    }

    public String getPipelineName() {
        return pipelineName;
    }

    public void setSourceUri(String sourceUri) {
        this.sourceUri = sourceUri;
    }

    public void setPipelineName(String pipelineName) {
        this.pipelineName = pipelineName;
    }

    public boolean validate() {
        return sourceUri != null && pipelineName != null
                && !sourceUri.isEmpty()
                && !pipelineName.isEmpty();
    }
}
