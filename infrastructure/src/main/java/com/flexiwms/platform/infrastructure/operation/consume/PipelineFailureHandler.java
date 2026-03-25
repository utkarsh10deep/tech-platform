package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;

import java.util.concurrent.CompletableFuture;

@FunctionalInterface
public interface PipelineFailureHandler {
    CompletableFuture<ConsumeResult> handleFailure(String consumerName,
                                                   String identifier,
                                                   String replayDestination,
                                                   Throwable ex,
                                                   Message message,
                                                   OperationContext context,
                                                   Pipeline pipeline);
}
