package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public interface MultiStageConsumePipeline<Decoded, Handled> extends ConsumePipeline {

    Optional<Decoded> decode(Message message, OperationContext context);

    CompletableFuture<Optional<Handled>> handle(Decoded decoded, OperationContext context);

    CompletableFuture<ConsumeResult> interpret(Handled handled, OperationContext context);

    @Override
    public BiFutureFunction<Message, OperationContext, ConsumeResult> toPipeline(ConsumeProperties properties) {
        return Consumer.multiStageToPipeline(properties, Decoder.from(this::decode), Handler.from(this::handle), Interpreter.from(this::interpret));
    }
}
