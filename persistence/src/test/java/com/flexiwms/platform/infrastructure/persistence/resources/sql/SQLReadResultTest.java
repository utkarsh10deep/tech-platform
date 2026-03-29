package com.flexiwms.platform.infrastructure.persistence.resources.sql;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SQLReadResultTest {

    @Test
    void emptyQueryResult_yieldsEmptyOptional() {
        QueryResult empty = List::of;
        SQLReadResult r = new SQLReadResult(empty);
        assertFalse(r.getResult().isPresent());
    }

    @Test
    void firstMessage_isReturned() {
        Message m = new Message();
        m.setData(new byte[] {1});
        QueryResult qr = () -> List.of(m);
        SQLReadResult r = new SQLReadResult(qr);
        assertTrue(r.getResult().isPresent());
        assertTrue(r.getResult().get().getData() instanceof byte[]);
    }
}
