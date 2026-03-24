package com.flexiwms.platform.infrastructure.resources.buffer;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.function.Action;
import com.flexiwms.platform.infrastructure.operation.DeadLetterWriter;
import com.flexiwms.platform.infrastructure.operation.OperationContextPool;
import com.flexiwms.platform.infrastructure.operation.ResourceOperations;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeFailure;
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
import com.flexiwms.platform.infrastructure.resources.TraceableMessage;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.infrastructure.utils.DisruptorWrapper;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import com.lmax.disruptor.BlockingWaitStrategy;
import com.lmax.disruptor.FatalExceptionHandler;
import com.lmax.disruptor.LifecycleAware;
import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.Sequence;
import com.lmax.disruptor.Sequencer;
import com.lmax.disruptor.WorkHandler;
import com.lmax.disruptor.WorkProcessor;
import com.lmax.disruptor.dsl.ProducerType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

final class BufferOperations implements ResourceOperations {

    private static final Logger log = LogManager.getLogger(BufferOperations.class);
    private static final RingBuffer<BufferMessageWrapper> ringBuffer;
    private static final AtomicInteger counter;
    private static final String DISRUPTOR_NAME = "bufferDisruptor";
    private static final String DISRUPTOR_THREAD = "bufferThread";

    static {
        DisruptorWrapper.DisruptorAttributes attributes =
                DisruptorWrapper.DisruptorAttributes.create()
                        .setProducerType(ProducerType.MULTI)
                        .setRingBufferSize(1024)
                        .setWaitStrategy(Optional.of(new BlockingWaitStrategy()));

        DisruptorWrapper<BufferMessageWrapper> disruptorWrapper =
                DisruptorWrapper.create(
                        DISRUPTOR_THREAD,
                        DISRUPTOR_NAME,
                        attributes,
                        BufferMessageWrapper::new,
                        List.of(),
                        Optional.empty());

        ringBuffer = disruptorWrapper.getLocalRingBuffer();
        counter = new AtomicInteger(0);
    }

    @Override
    public CompletableFuture<ReadResult> read(final ReadInformation readInfo,
                                              final ResourceDefinition resourceDefinition)
            throws NonTransientException {
        throw new NonTransientException(
                new UnsupportedOperationException("Operation is not supported for this resource"));
    }

    @Override
    public CompletableFuture<WriteResult> write(final WriteInformation writeInfo,
                                                final ResourceDefinition resourceDefinition,
                                                final Message message)
            throws NonTransientException {

        final var writeOperation = new CompletableFuture<WriteResult>();
        final var bufferDefinition = (BufferDefinition) resourceDefinition;
        final var sequenceId = ringBuffer.next();

        try {
            final var messageWrapper = ringBuffer.get(sequenceId);
            messageWrapper.setName(bufferDefinition.getName());
            messageWrapper.getConsumersCount().set(0);

            messageWrapper
                    .getMessage()
                    .setData(message.getData(Object.class))
                    .setSyncWriteOperation(writeOperation);

            messageWrapper
                    .getMessage()
                    .extractHeadersFromMessage(
                            message,
                            writeInfo.getTraceHeaders(),
                            writeInfo.getOperationHeaders());

        } finally {
            ringBuffer.publish(sequenceId);
        }

        if (bufferDefinition.isWriteSync()) {
            writeOperation.complete(WriteResult.EMPTY);
        }

        return writeOperation;
    }

    @Override
    public CompletableFuture<ReadManyResult> readMany(final ReadInformation readInfo,
                                                      final ResourceDefinition definition)
            throws NonTransientException {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(final WriteInformation writeInfo,
                                                        final ResourceDefinition definition,
                                                        final List<Message> messages) {
        throw new UnsupportedOperationException();
    }

    @Override
    public ConsumeToken consume(final ConsumeInformation information,
                                final ResourceDefinition resourceDefinition,
                                final Function<Message, CompletableFuture<ConsumeResult>> consumer) {

        final var bufferDefinition = (BufferDefinition) resourceDefinition;

        final var startPosition = bufferDefinition.isStartFromEarliest()
                ? Sequencer.INITIAL_CURSOR_VALUE
                : ringBuffer.getCursor();

        final var workSequence = new Sequence(startPosition);
        final var dynamicHandler =
                new DynamicHandler(information, bufferDefinition, consumer);

        final var workProcessor =
                new WorkProcessor<>(
                        ringBuffer,
                        ringBuffer.newBarrier(),
                        dynamicHandler,
                        new FatalExceptionHandler(),
                        workSequence);

        ringBuffer.addGatingSequences(workProcessor.getSequence());

        final var consumeToken =
                new ConsumeToken(
                        Action.NOTHING,
                        () -> {
                            log.warn(
                                    "Consume cancelled for operation={}",
                                    bufferDefinition.getIdentifier());

                            try {
                                workProcessor.halt();
                                dynamicHandler.awaitShutdown();
                            } catch (InterruptedException ex) {
                                Thread.currentThread().interrupt();
                                log.error("Consume cancel was interrupted", ex);
                            } finally {
                                ringBuffer.removeGatingSequence(workProcessor.getSequence());
                            }
                        });

        final var operationId =
                String.format(
                        "Buffer|%s-Consume-%d",
                        bufferDefinition.getName(),
                        counter.incrementAndGet());

        final var consume = new Thread(workProcessor);
        consume.setName(String.format("Consume|%s", operationId));
        consume.setDaemon(true);
        consume.start();

        return consumeToken;
    }

    private static class DynamicHandler
            implements WorkHandler<BufferMessageWrapper>, LifecycleAware {

        private static final AtomicInteger consumersCount = new AtomicInteger(0);

        private final CountDownLatch shutdownLatch = new CountDownLatch(1);
        private final String name;
        private final Function<Message, CompletableFuture<ConsumeResult>> consumer;
        private final ConsumeInformation information;
        private final BufferDefinition definition;

        DynamicHandler(final ConsumeInformation information,
                       final BufferDefinition definition,
                       final Function<Message, CompletableFuture<ConsumeResult>> consumer) {
            this.information = information;
            this.name = definition.getName();
            this.definition = definition;
            this.consumer = consumer;
        }

        @Override
        public void onStart() {
            consumersCount.incrementAndGet();
        }

        @Override
        public void onShutdown() {
            shutdownLatch.countDown();
            consumersCount.decrementAndGet();
        }

        void awaitShutdown() throws InterruptedException {
            shutdownLatch.await();
        }

        @Override
        public void onEvent(final BufferMessageWrapper event) {

            if (event.getName().equals(name)) {
                completeWriteOperation(event);
                return;
            }

            final var bufferMessage = event.getMessage();

            final var message =
                    MessagePool.getInstance()
                            .get()
                            .setId(UUIDUtil.newUUIDWithoutDashes())
                            .setName(name)
                            .setData(bufferMessage.getData())
                            .setTimestamp(DateTimeUtil.getUtcNow())
                            .setVersion("1.0");

            try {
                bufferMessage.addHeadersIntoMessage(
                        message,
                        information.getTraceHeaders(),
                        information.getOperationHeaders(),
                        definition.getStaticHeaders());

                final var partitionId =
                        information.getPartitionId()
                                .apply(message.getMetadata());

                partitionId.ifPresent(message::setPartitionId);

            } catch (Exception exception) {

                log.error(
                        "Exception happened during pre-processing. Will dead letter the poison message",
                        exception);

                final var deadLetterContext =
                        new DeadLetterWriter.Context(
                                information.getPipelineName(),
                                definition.getUri(),
                                definition.getReplayDestination()
                                        .orElse(ConsumeFailure.NO_REPLAY_DESTINATION_INDICATOR),
                                exception,
                                true,
                                OperationContextPool.create());

                DeadLetterWriter.writeSync(
                        deadLetterContext,
                        event.toString().getBytes(),
                        Settings.getInstance().getDefaultDeadLetterSink());

                message.dispose();
                return;
            }

            consumer.apply(message)
                    .handle(
                            (ConsumeResult r, Throwable ex) -> {
                                if (ex != null) {
                                    bufferMessage
                                            .getSyncWriteOperation()
                                            .completeExceptionally(ex);
                                    bufferMessage.clear();
                                } else {
                                    completeWriteOperation(event);
                                }

                                message.dispose();
                                return null;
                            })
                    .join();
        }

        private void completeWriteOperation(final BufferMessageWrapper event) {
            final var bufferMessage = event.getMessage();

            if (event.getConsumersCount().incrementAndGet()
                    >= consumersCount.get()
                    && bufferMessage.getSyncWriteOperation() != null) {

                bufferMessage
                        .getSyncWriteOperation()
                        .complete(WriteResult.EMPTY);

                bufferMessage.clear();
            }
        }
    }

    private static class BufferMessageWrapper {

        private final AtomicInteger consumersCount = new AtomicInteger(0);
        private String name;
        private BufferMessage message;

        public BufferMessageWrapper() {
            message = new BufferMessage();
        }

        public String getName() {
            return name;
        }

        public void setName(final String name) {
            this.name = name;
        }

        public BufferMessage getMessage() {
            return message;
        }

        public AtomicInteger getConsumersCount() {
            return consumersCount;
        }

        @Override
        public String toString() {
            return "BufferMessageWrapper{" +
                    "consumersCount=" + consumersCount +
                    ", name='" + name + '\'' +
                    ", message=" + message +
                    '}';
        }
    }

    private static class BufferMessage implements TraceableMessage {

        private final Map<String, Object> headers = new HashMap<>();
        private Object data;
        private CompletableFuture<WriteResult> syncWriteOperation;

        @Override
        public void setHeader(final String key, final Object value) {
            headers.put(key, value);
        }

        @Override
        public Map<String, Object> getHeaders() {
            return headers;
        }

        public Object getData() {
            return data;
        }

        public BufferMessage setData(final Object data) {
            this.data = data;
            return this;
        }

        public CompletableFuture<WriteResult> getSyncWriteOperation() {
            return syncWriteOperation;
        }

        public BufferMessage setSyncWriteOperation(
                final CompletableFuture<WriteResult> syncWriteOperation) {
            this.syncWriteOperation = syncWriteOperation;
            return this;
        }

        public void clear() {
            headers.clear();
            data = null;
            syncWriteOperation = null;
        }

        @Override
        public String toString() {
            return "BufferMessage{" +
                    "headers=" + headers +
                    ", data=" + data +
                    ", syncWriteOperation=" + syncWriteOperation +
                    '}';
        }
    }
}
