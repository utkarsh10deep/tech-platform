package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

@FunctionalInterface
public interface PipelineFailureHandler {
    CompletableFuture<ConsumeResult> handleFailure(String consumerName,
                                                   String identifier,
                                                   Throwable ex,
                                                   Message message,
                                                   OperationContext context,
                                                   BiFunction<Message, OperationContext, ConsumeResult> pipeline);
}
