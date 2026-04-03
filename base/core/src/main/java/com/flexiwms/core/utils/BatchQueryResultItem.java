package com.flexiwms.core.utils;

import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;

public class BatchQueryResultItem {

    private QueryResult queryResult;
    private Exception exception;

    public BatchQueryResultItem(QueryResult queryResult, Exception exception) {
        this.queryResult = queryResult;
        this.exception = exception;
    }

    public QueryResult getQueryResult() {
        return queryResult;
    }

    public Exception getException() {
        return exception;
    }
}
