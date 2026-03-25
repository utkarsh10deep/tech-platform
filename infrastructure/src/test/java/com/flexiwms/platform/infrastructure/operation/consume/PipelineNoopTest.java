package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertSame;

class PipelineNoopTest {

    /** Subclass to access protected {@link OperationContext} constructor. */
    private static final class TestContext extends OperationContext {}

    @Test
    void noop_and_noOp_returnSameEmptyResult() throws ExecutionException, InterruptedException {
        Message message = new Message();
        OperationContext ctx = new TestContext();
        ConsumeResult a = Pipeline.noop().execute(message, ctx).get();
        ConsumeResult b = Pipeline.noOp().execute(message, ctx).get();
        assertSame(a, b);
    }
}
