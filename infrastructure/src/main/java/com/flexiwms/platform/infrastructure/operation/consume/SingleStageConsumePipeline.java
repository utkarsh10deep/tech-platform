package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.operation.OperationContext;

import java.util.concurrent.CompletableFuture;

public interface SingleStageConsumePipeline extends ConsumePipeline{
    CompletableFuture<Void> stage(Message message, OperationContext context);

    default BiFutureFunction<Message, OperationContext, ConsumeResult> toPipeline(final ConsumeProperties properties) {
        return Consumer.singleStageToPipeline(properties, SingleStage.from(this::stage));
    }
}
