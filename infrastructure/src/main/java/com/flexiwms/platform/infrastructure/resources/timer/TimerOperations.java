package com.flexiwms.platform.infrastructure.resources.timer;


import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.function.Action;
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
import com.flexiwms.platform.infrastructure.utils.IsolationBoundaryTag;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Optional;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static com.flexiwms.platform.infrastructure.utils.DateTimeUtil.getUtcNow;

final class TimerOperations implements ResourceOperations {

    private static final Logger log = LogManager.getLogger(TimerOperations.class);

    @Override
    public CompletableFuture<ReadResult> read(final ReadInformation readInfo,
                                              final ResourceDefinition resourceDefinition) {
        return CompletableFuture.failedFuture(
                new NonTransientException(new UnsupportedOperationException("Operation is not supported for this resource")));
    }

    @Override
    public CompletableFuture<WriteResult> write(final WriteInformation writeInfo,
                                                final ResourceDefinition resourceDefinition,
                                                final Message message) {
        return CompletableFuture.failedFuture(
                new NonTransientException(new UnsupportedOperationException("Operation is not supported for this resource")));
    }

    @Override
    public ConsumeToken consume(ConsumeInformation information,
                                ResourceDefinition resourceDefinition,
                                Function<Message, CompletableFuture<ConsumeResult>> consumer) {

        final var timerDefinition = (TimerDefinition) resourceDefinition;
        final var timer = new Timer();

        final var consumeToken = new ConsumeToken(Action.NOTHING, () -> {
            timer.cancel();
            log.warn("Consume cancelled for operation={}", timerDefinition.getIdentifier());
        });

        final var coordinator =
                new ConsumeCoordinator
                        .ConsumeCoordinatorBuilder(consumer)
                        .withOnConsume((Message x, Boolean __) -> {
                            log.debug("Successfully consumed message id={}", x::getId);
                            return CompletableFuture.completedFuture(true);
                        })
                        .withOnError((Message x, Throwable ex) -> {
                            log.error("Failed to consume message id={} error={}", x.getId(), ex);
                            return Optional.empty();
                        })
                        .withOnCancel(consumeToken::cancel)
                        .withBufferSize(32)
                        .withProcessAsync(timerDefinition.consumeAsync())
                        .withMultiProducer(false)
                        .withThreadName("timerThread")
                        .withParallelismFactor(information.getParallelismFactor())
                        .withPipelineName(information.getPipelineName())
                        .build();

        final var counter = new AtomicInteger(0);

        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                if (Settings.getInstance().isShutdownInitiated()) {
                    consumeToken.cancel();
                    return;
                }

                final var name = String.valueOf(counter.incrementAndGet());
                final var id = UUIDUtil.newUUIDWithoutDashes();
                log.debug("Timer ticked name={} id={}", () -> name, () -> id);

                final var message =
                        MessagePool
                                .getInstance()
                                .get()
                                .setId(id)
                                .setName(name)
                                .setData(new byte[0])
                                .setTimestamp(getUtcNow())
                                .setVersion("1.0");

                final var operationInfo = message.getOperationInfo();
                operationInfo
                        .setOperationName("PlatformTimer")
                        .setTimestamp(message.getTimestamp());

                final var staticHeaders = timerDefinition.getStaticHeaders();
                if (staticHeaders != null && !staticHeaders.isEmpty()) {
                    staticHeaders.forEach((String k, String v) -> message.addMetadata(k, v));
                }

                IsolationBoundaryTag isolationBoundaryTag = Settings.getInstance().getIsolationBoundaryTag();
                if (isolationBoundaryTag != null && isolationBoundaryTag.getValue() != null) {
                    message.addMetadata(isolationBoundaryTag.getKey(), isolationBoundaryTag.getValue());
                }

                coordinator.publish(message);
            }
        }, timerDefinition.getInitialDelayMilliseconds(), timerDefinition.getPeriodMilliseconds());

        return consumeToken;
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(WriteInformation writeInfo,
                                                        ResourceDefinition definition,
                                                        List<Message> messages) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletableFuture<ReadManyResult> readMany(final ReadInformation readInfo,
                                                      final ResourceDefinition definition) {
        return CompletableFuture.failedFuture(new UnsupportedOperationException());
    }
}
