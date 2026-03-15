package com.flexiwms.platform.infrastructure.operation.write;

import java.util.List;

public class WriteManyResult {

    private List<WriteManyResultItem> failedResults;
    private List<WriteManyResultItem> successResults;

    public WriteManyResult(List<WriteManyResultItem> failedResults, List<WriteManyResultItem> successResults) {
        this.failedResults = failedResults;
        this.successResults = successResults;
    }

    public List<WriteManyResultItem> getFailedResults() {
        return failedResults;
    }
    public List<WriteManyResultItem> getSuccessResults() {
        return successResults;
    }
}
