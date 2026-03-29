package com.flexiwms.platform.infrastructure.persistence.resources.sql;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;

import java.util.Optional;

public class SQLReadResult implements ReadResult {
    private final Message result;

    public SQLReadResult(final QueryResult queryResult) {
        if (queryResult == null || queryResult.getResults().isEmpty()) {
            result = null;
            return;
        }
        result = queryResult.getResults().get(0);
    }

    @Override
    public Optional<Message> getResult() {
        return Optional.ofNullable(result);
    }
}
