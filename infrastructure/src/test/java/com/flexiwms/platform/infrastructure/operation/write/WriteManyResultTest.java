package com.flexiwms.platform.infrastructure.operation.write;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class WriteManyResultTest {

    @Test
    void accessors() {
        List<WriteManyResultItem> ok = List.of();
        List<WriteManyResultItem> fail = List.of(new WriteManyResultItem(WriteResult.EMPTY, new RuntimeException("e")));
        WriteManyResult r = new WriteManyResult(fail, ok);
        assertSame(fail, r.getFailedResults());
        assertSame(ok, r.getSuccessResults());
    }
}
