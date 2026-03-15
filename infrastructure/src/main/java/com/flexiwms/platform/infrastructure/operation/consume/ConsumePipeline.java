package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;

public interface ConsumePipeline {
    BiFutureFunction<Message, OperationContext, ConsumeResult> toPipeline(final ConsumeProperties properties);
}
