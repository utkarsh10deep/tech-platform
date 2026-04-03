package com.flexiwms.core.utils;

import java.util.List;

public class BatchQueryResult {

    private List<BatchQueryResultItem> successResults;
    private List<BatchQueryResultItem> failedResults;

    public BatchQueryResult(List<BatchQueryResultItem> successResults,
                            List<BatchQueryResultItem> failedResults) {
        this.successResults = successResults;
        this.failedResults = failedResults;
    }

    public List<BatchQueryResultItem> getFailedResults() {
        return failedResults;
    }

    public List<BatchQueryResultItem> getSuccessResults() {
        return successResults;
    }
}
