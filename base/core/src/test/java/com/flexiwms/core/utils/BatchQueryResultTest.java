package com.flexiwms.core.utils;

import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class BatchQueryResultTest {

    @Test
    void item_and_result_exposeStoredValues() {
        QueryResult queryResult = List::of;
        var cause = new IllegalStateException("boom");
        var successItem = new BatchQueryResultItem(queryResult, null);
        var failureItem = new BatchQueryResultItem(null, cause);

        var result = new BatchQueryResult(List.of(successItem), List.of(failureItem));

        assertSame(queryResult, successItem.getQueryResult());
        assertEquals(cause, failureItem.getException());
        assertEquals(List.of(successItem), result.getSuccessResults());
        assertEquals(List.of(failureItem), result.getFailedResults());
    }
}
