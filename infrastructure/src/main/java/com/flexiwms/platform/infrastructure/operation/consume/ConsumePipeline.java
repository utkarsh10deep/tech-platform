package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.operation.OperationContext;

public interface ConsumePipeline {
    BiFutureFunction<Message, OperationContext, ConsumeResult> toPipeline(final ConsumeProperties properties);
}
