package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConsumeResultTest {

    @Test
    void emptyResult_cannotChangeCancelled() {
        assertThrows(NonTransientException.class, () -> ConsumeResult.EMPTY.setCancelled(true));
    }

    @Test
    void emptyResult_exposesProjectionFuture() {
        assertNotNull(ConsumeResult.EMPTY.getProjection());
    }
}
