package com.flexiwms.platform.infrastructure.utils;

import com.flexiwms.platform.infrastructure.data.ArchivalMessage;
import com.flexiwms.platform.infrastructure.data.ArchivalMessagePool;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.exceptions.BasicDisruptorExceptionHandler;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.operation.write.Writer;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.lmax.disruptor.BlockingWaitStrategy;
import com.lmax.disruptor.EventHandler;
import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.dsl.ProducerType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import static com.flexiwms.platform.infrastructure.operation.OperationContext.PROJECTION_SINK;

public final class ProjectionMessageEnricher {

    public enum OperationType {
        SINGLE_STAGE,
        DECODE,
        HANDLE,
        INTERPRET,
        WRITE,
        BOOKMARK
    }

    private final Map<String, Map<String, ArchivalMessage>> correlationIdMappedToProjectionMessage;
    private final Map<String, RingBuffer<ProjectionMessageWrapper>> ringBufferMap;

    private static final ProjectionMessageEnricher instance = new ProjectionMessageEnricher();
    private static final Logger log = LogManager.getLogger(ProjectionMessageEnricher.class);

    private static final String POD_NAME = "POD_NAME";
    private static final String POD_NAMESPACE = "POD_NAMESPACE";

    public static final java.util.function.Consumer<WriteResult> EMPTY_CONSUMER = writeResult -> {
    };

    private ProjectionMessageEnricher() {
        correlationIdMappedToProjectionMessage = new ConcurrentHashMap<>();
        ringBufferMap = new ConcurrentHashMap<>();
    }

    private RingBuffer<ProjectionMessageWrapper> setupDisruptor(final String threadName,
                                                                final String disruptorName) {

        DisruptorWrapper.DisruptorAttributes disruptorAttributes = DisruptorWrapper
                .DisruptorAttributes
                .create()
                .setProducerType(ProducerType.MULTI)
                .setRingBufferSize(1024)
                .setWaitStrategy(Optional.of(new BlockingWaitStrategy()));

        List<EventHandler<ProjectionMessageWrapper>> handlers = List.of(
                (wrapper, sequence, endOfBatch) -> eventHandler(wrapper)
        );

        DisruptorWrapper<ProjectionMessageWrapper> disruptorWrapper = DisruptorWrapper.create(
                threadName,
                disruptorName,
                disruptorAttributes,
                ProjectionMessageWrapper::new,
                handlers,
                Optional.of(new BasicDisruptorExceptionHandler<>())
        );

        return disruptorWrapper.getLocalRingBuffer();
    }

    public static ProjectionMessageEnricher getInstance() {
        return instance;
    }

    private <T, U extends OperationContext, R> CompletableFuture<R> enrichProjectionMessage(
            BiFutureFunction<T, U, R> function,
            T t,
            U u,
            OperationType operationType) {

        final long start = System.currentTimeMillis();
        CompletableFuture<R> result;

        try {
            result = function.apply(t, u)
                    .whenComplete((r, throwable) ->
                            enrichAccordingToStage(operationType, t, u, r, throwable, start));
        } catch (Throwable e) {
            enrichAccordingToStage(operationType, t, u, null, e, start);
            throw e;
        }

        return result;
    }

    private <T, U extends OperationContext, R> void enrichAccordingToStage(
            OperationType operationType,
            T t,
            U u,
            R r,
            Throwable throwable,
            long start) {

        final long end = System.currentTimeMillis();
        final long elapsed = end - start;

        final String correlationId = u.getTraceInfo().getTraceId();

        ArchivalMessage archivalMessage = correlationIdMappedToProjectionMessage
                .computeIfAbsent(u.getOperationHandlerName(), k -> new ConcurrentHashMap<>())
                .computeIfAbsent(correlationId, k -> ArchivalMessagePool.getInstance().get());

        switch (operationType) {

            case SINGLE_STAGE -> {
                var inboundPayload = (Message) t;
                inboundPayload.acquireReference();
                archivalMessage
                        .setInboundPayload(inboundPayload)
                        .setSingleStageException(throwable);
            }

            case DECODE -> {
                var inboundPayload = (Message) t;
                inboundPayload.acquireReference();
                archivalMessage
                        .setInboundPayload(inboundPayload)
                        .setSourceResource(inboundPayload.getOperationInfo().getOperationName())
                        .setDecodeTimes(elapsed)
                        .setDecodeException(throwable);
            }

            case HANDLE -> archivalMessage
                    .setHandleTimes(elapsed)
                    .setHandleException(throwable)
                    .setHandledObject(r);

            case INTERPRET -> archivalMessage
                    .setInterpretTimes(elapsed)
                    .setInterpretException(throwable);

            case WRITE -> {
                if (t instanceof List<?>) {
                    var outbounds = (List<Message>) t;
                    outbounds.forEach(x -> {
                        x.acquireReference();
                        archivalMessage
                                .setWriteTime(x.getId(), elapsed)
                                .setSinkResource(x.getOperationInfo().getOperationName())
                                .setWriteException(x.getId(), throwable)
                                .setOutboundPayload(x);
                    });
                } else {
                    var outbound = (Message) t;
                    outbound.acquireReference();
                    archivalMessage
                            .setWriteTime(outbound.getId(), elapsed)
                            .setSinkResource(outbound.getOperationInfo().getOperationName())
                            .setWriteException(outbound.getId(), throwable)
                            .setOutboundPayload(outbound);
                }
            }

            case BOOKMARK -> {
                u.acquireReference();
                var handlerName = u.getOperationHandlerName();
                var projectionSink = (String) u.getProperty(PROJECTION_SINK);

                archivalMessage
                        .setPodName(System.getenv(POD_NAME))
                        .setNameSpace(System.getenv(POD_NAMESPACE))
                        .setHandlerName(handlerName);

                Runnable whenProjectionWriteComplete = () -> {
                    correlationIdMappedToProjectionMessage.get(handlerName).remove(correlationId);
                    archivalMessage.disposeInboundPayload();
                    archivalMessage.disposeOutboundPayloads();
                    archivalMessage.dispose();
                };

                ((ConsumeResult) r).getProjection().complete(true);

                var ringBuffer = ringBufferMap.computeIfAbsent(handlerName,
                        k -> setupDisruptor(handlerName + "-projectionThread",
                                handlerName + "-projection"));

                long sequenceId = ringBuffer.next();
                ProjectionMessageWrapper wrapper = ringBuffer.get(sequenceId);

                wrapper.setProjectionMessageFuture(() -> {
                    try {
                        var startTime = archivalMessage.getInboundMessageCreationTimeInMs();
                        archivalMessage.setE2eTime(end - startTime);

                        var projectionSinkResource = ResourceFactory.parse(projectionSink);
                        archivalMessage.setProjectionSink(projectionSinkResource.getIdentifier());

                        var messageToWrite = MessagePool.getInstance().get()
                                .setId(UUIDUtil.newUUIDWithoutDashes())
                                .setTimestamp(DateTimeUtil.getUtcNow())
                                .addMetadata("correlationId", correlationId)
                                .addMetadata("operationName",
                                        "ProjectionMessage_" + u.getOperationHandlerName())
                                .setData(archivalMessage.toJson().getBytes());

                        return Writer.writeToProjectionBuffer(messageToWrite, u, projectionSinkResource)
                                .whenComplete((projectionResult, projectionException) -> {
                                    if (projectionException != null) {
                                        log.error("Projection Message could not be written to project sink. Disposing and moving on.",
                                                projectionException);
                                    } else {
                                        log.debug("Write to projection sink successful. Projection message id is {}",
                                                messageToWrite.getId());
                                    }
                                    whenProjectionWriteComplete.run();
                                }).thenAccept(EMPTY_CONSUMER);

                    } catch (Exception e) {
                        log.error("Projection Message could not be written to project sink. Disposing and moving on.",
                                e);
                        whenProjectionWriteComplete.run();
                        throw new NonTransientException(e);
                    }
                });

                ringBuffer.publish(sequenceId);
            }
        }
    }

    private void eventHandler(ProjectionMessageWrapper wrapper) {
        wrapper.getProjectionMessageFuture()
                .get()
                .thenAccept(v -> log.trace("Completed Projection message"))
                .join();
    }

    public <T, U extends OperationContext, R> BiFutureFunction<T, U, R> withEnrichProjectionMessage(
            BiFutureFunction<T, U, R> function,
            OperationType operationType) {

        return (t, u) -> enrichProjectionMessage(function, t, u, operationType);
    }

    private static class ProjectionMessageWrapper {
        private Supplier<CompletableFuture<Void>> projectionMessageFuture;

        Supplier<CompletableFuture<Void>> getProjectionMessageFuture() {
            return projectionMessageFuture;
        }

        void setProjectionMessageFuture(Supplier<CompletableFuture<Void>> projectionMessageFuture) {
            this.projectionMessageFuture = projectionMessageFuture;
        }
    }
}
