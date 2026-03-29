package com.flexiwms.platform.infrastructure.persistence.resources.sql;


import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.read.ReadManyResult;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;

import java.util.Collections;
import java.util.List;

class SQLReadManyResult implements ReadManyResult {

    private final List<Message> results;

    public SQLReadManyResult(final QueryResult queryResult) {
        if (queryResult == null || queryResult.getResults().isEmpty()) {
            results = Collections.emptyList();
            return;
        }

        results = queryResult.getResults();
    }

    @Override
    public List<Message> getResults() {
        return results;
    }
}
