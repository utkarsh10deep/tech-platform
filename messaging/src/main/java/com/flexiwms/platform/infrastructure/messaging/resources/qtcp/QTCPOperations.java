package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;


import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.function.Action;
import com.flexiwms.platform.infrastructure.function.FutureConsumer;
import com.flexiwms.platform.infrastructure.operation.ResourceOperations;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeCoordinator;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeToken;
import com.flexiwms.platform.infrastructure.operation.read.ReadInformation;
import com.flexiwms.platform.infrastructure.operation.read.ReadManyResult;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteInformation;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.selector.mapselector.MapSelector;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class QTCPOperations implements ResourceOperations {

    private static final Logger log = LogManager.getLogger(QTCPOperations.class);

    public static final String UNSUPPORTED_OP_MESSAGE = "Operation is not supported for this resource";

    @Override
    public CompletableFuture<ReadResult> read(ReadInformation readInfo, ResourceDefinition rd) {
        throw new NonTransientException(new UnsupportedOperationException(UNSUPPORTED_OP_MESSAGE));
    }

    @Override
    public CompletableFuture<ReadManyResult> readMany(ReadInformation readInfo, ResourceDefinition rd) {
        throw new NonTransientException(new UnsupportedOperationException(UNSUPPORTED_OP_MESSAGE));
    }

    @Override
    public ConsumeToken consume(ConsumeInformation consumeInfo,
                                ResourceDefinition rd,
                                Function<Message, CompletableFuture<ConsumeResult>> consumer) {

        final var def = (QTCPDefinition) rd;
        final var consumeToken = getConsumeToken();

        var consumeCoordinator =
                new ConsumeCoordinator.ConsumeCoordinatorBuilder(consumer)
                        .withOnConsume((Message message, Boolean forced) -> consumeToken.complete(message))
                        .withOnCancel(consumeToken::cancel)
                        .withBufferSize(512)
                        .withProcessAsync(def.consumeAsync())
                        .withMultiProducer(false)
                        .withThreadName(def.getIdentifier() + "-Consume")
                        .withPipelineName(consumeInfo.getPipelineName())
                        .withSelector(MapSelector.createInstance(def.getSelector()))
                        .build();

        TCPConnectionFactory.connect(def, consumeCoordinator);
        return consumeToken;
    }

    private static @NotNull ConsumeToken getConsumeToken() {

        final FutureConsumer<Message> complete = (Message message) -> {
            message.dispose();
            return CompletableFuture.completedFuture(true);
        };

        return new ConsumeToken(
                Action.NOTHING,
                () -> log.debug("{}", () -> "Cancel operation not yet implemented for QTCP resources"),
                complete
        );
    }

    @Override
    public CompletableFuture<WriteResult> write(WriteInformation writeInfo,
                                                ResourceDefinition rd,
                                                Message message) {

        final var result = new CompletableFuture<WriteResult>();
        final var def = (QTCPDefinition) rd;

        TCPConnectionFactory.connect(def);
        ChannelHandlerContext ctx = TCPChannelUtil.getChannelContext(def.getIdentifier());

        if (ctx != null) {
            var channelFuture = QTCPSocketHandler.writeAndFlush(ctx, message);

            if (channelFuture != null) {
                channelFuture.addListener((ChannelFutureListener) cf -> {
                    if (cf.isSuccess()) {
                        log.debug("Wrote message={} to resource={}",
                                () -> new String(message.getData()),
                                def::getIdentifier);
                        result.complete(null);
                    } else {
                        result.completeExceptionally(new Throwable(cf.cause()));
                    }
                });
            } else {
                result.completeExceptionally(new Throwable(
                        String.format("Write operation to %s was unsuccessful", def.getIdentifier())
                ));
            }
        } else {
            result.completeExceptionally(new Throwable(
                    String.format("Cannot perform write, connection to %s is not active", def.getIdentifier())
            ));
        }

        return result;
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(WriteInformation writeInfo,
                                                        ResourceDefinition rd,
                                                        List<Message> messages) {
        throw new NonTransientException(new UnsupportedOperationException(UNSUPPORTED_OP_MESSAGE));
    }
}
