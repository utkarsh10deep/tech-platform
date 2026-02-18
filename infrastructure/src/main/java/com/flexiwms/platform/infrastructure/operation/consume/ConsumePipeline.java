package com.flexiwms.platform.infrastructure.operation.consume;

public interface ConsumePipeline {
    BiFutureFunction<Message, OperationContext, ConsumeResult> toPipeline(final ConsumeProperties properties);
}
