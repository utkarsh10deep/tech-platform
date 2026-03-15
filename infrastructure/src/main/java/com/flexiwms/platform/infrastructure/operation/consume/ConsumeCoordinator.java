package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.ConsumeException;
import com.flexiwms.platform.infrastructure.function.Action;
import com.flexiwms.platform.infrastructure.function.BiFutureConsumer;
import com.flexiwms.platform.infrastructure.selector.mapselector.MapSelector;
import com.flexiwms.platform.infrastructure.utils.DisruptorWrapper;
import com.flexiwms.platform.infrastructure.utils.HashingUtil;
import com.flexiwms.platform.infrastructure.utils.IsolationBoundaryTag;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import com.lmax.disruptor.BlockingWaitStrategy;
import com.lmax.disruptor.EventHandler;
import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.dsl.ProducerType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.IntStream;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Class that represents the orchestrator used by the resource implementations
 * to feed the consume pipeline with new messages as they arrive.
 * Depending on configuration it may internally use a Disruptor ring buffer
 * to manage messages.
 */
public final class ConsumeCoordinator {

    private static final Logger log = LogManager.getLogger(ConsumeCoordinator.class);
    private static final Integer MAX_PARALLELISM_FACTOR = 10;

    private final BiFutureConsumer<Message, Boolean> onConsume;
    private final BiFunction<Message, Throwable, Optional<Throwable>> onError;
    private final Action onCancel;
    private final boolean isMultiProducer;
    private final boolean processAsync;
    private final boolean isArchivalEnabled;
    private final MapSelector selector;
    private final Function<Message, CompletableFuture<ConsumeResult>> consumer;

    private DisruptorWrapper<MessageWrapper> disruptorWrapper;
    private RingBuffer<MessageWrapper> ringBuffer;

    private final int parallelismFactor;

    private ConsumeCoordinator(
            final Function<Message, CompletableFuture<ConsumeResult>> consumer,
            final BiFutureConsumer<Message, Boolean> onConsume,
            final BiFunction<Message, Throwable, Optional<Throwable>> onError,
            final Action onCancel,
            final int bufferSize,
            final boolean processAsync,
            final boolean isArchivalEnabled,
            final boolean isMultiProducer,
            final String threadName,
            final String pipelineName,
            final MapSelector selector,
            final int parallelismFactor) {

        checkNotNull(consumer);
        checkNotNull(onConsume);
        checkNotNull(onError);
        checkNotNull(onCancel);
        checkNotNull(selector);

        this.consumer = consumer;
        this.onConsume = onConsume;
        this.onError = onError;
        this.onCancel = onCancel;
        this.isMultiProducer = isMultiProducer;
        this.processAsync = processAsync;
        this.isArchivalEnabled = isArchivalEnabled;
        this.selector = selector;
        this.parallelismFactor = parallelismFactor;

        if (processAsync) {
            setupDisruptor(bufferSize, isMultiProducer, threadName, pipelineName, parallelismFactor);
        }

        log.info(
                "Starting consume coordinator with bufferSize={}, multiProducer={}, threadName={}, pipelineName={}, processAsync={}, selector={}",
                bufferSize, isMultiProducer, threadName, pipelineName, processAsync, selector);
    }

    private int adjustSize(int size) {
        return size == 1 ? 1 : Integer.highestOneBit(size - 1) * 2;
    }

    private void setupDisruptor(
            final int size,
            final boolean isMultiProducer,
            final String threadName,
            final String pipelineName,
            int parallelismFactor) {

        final var producerType =
                isMultiProducer ? ProducerType.MULTI : ProducerType.SINGLE;

        if (parallelismFactor > MAX_PARALLELISM_FACTOR) {
            log.warn(
                    "Provided parallelismFactor greater than threshold, setting to max value {}",
                    MAX_PARALLELISM_FACTOR);
            parallelismFactor = MAX_PARALLELISM_FACTOR;
        }

        final var disruptorAttributes =
                DisruptorWrapper.DisruptorAttributes
                        .create()
                        .setProducerType(producerType)
                        .setRingBufferSize(adjustSize(size))
                        .setWaitStrategy(Optional.of(new BlockingWaitStrategy()));

        final var handlers = createHandlers(parallelismFactor);

        disruptorWrapper =
                DisruptorWrapper.create(
                        threadName,
                        pipelineName,
                        disruptorAttributes,
                        MessageWrapper::new,
                        handlers,
                        null,
                        Optional.empty());

        ringBuffer = disruptorWrapper.getLocalRingBuffer();
    }

    private List<EventHandler<MessageWrapper>> createHandlers(final int count) {
        return IntStream
                .range(0, count)
                .mapToObj(value -> createHandler(count, value))
                .toList();
    }

    private EventHandler<MessageWrapper> createHandler(final int count, final int index) {

        String handlerId = "handler_" + (index + 1);

        return (messageWrapper, l, b) -> {

            final var partitionId = messageWrapper.getPartitionId();
            final var hash = HashingUtil.hashFromUUID(partitionId, count);

            if (hash == index) {
                messageWrapper.setHandlerId(handlerId);
                eventHandler(messageWrapper);
            }
        };
    }

    public boolean filterMessageBasedOnIsolationTag(Message message) {

        IsolationBoundaryTag isolationBoundaryTag =
                Settings.getInstance().getIsolationBoundaryTag();

        if (isolationBoundaryTag != null) {

            String key = isolationBoundaryTag.getKey();
            String value = isolationBoundaryTag.getValue();

            return Objects.equals(message.getMetadata().get(key), value);
        }

        return false;
    }

    public void publish(Message message) {

        if (!filterIn(message)) {
            onConsume.accept(message, true).join();
            return;
        }

        publishInternal(message);
    }

    void publishInternal(final Message message) {

        if (filterMessageBasedOnIsolationTag(message)) {
            onConsume.accept(message, true).join();
            return;
        }

        if (!processAsync) {
            handleMessage(message);
        } else {

            final var sequenceId = ringBuffer.next();

            try {

                final var messageWrapper = ringBuffer.get(sequenceId);

                messageWrapper
                        .setPartitionId(
                                message.getPartitionId()
                                        .orElse(UUIDUtil.newUUIDWithoutDashes()))
                        .setMessage(message);

            } finally {
                ringBuffer.publish(sequenceId);
            }
        }
    }

    private boolean filterIn(final Message message) {

        return selector == MapSelector.TRUE_SELECTOR ||
                (selector != MapSelector.FALSE_SELECTOR &&
                        selector.getExpression().evaluate(message.getMetadata()));
    }

    private void eventHandler(MessageWrapper messageWrapper) {

        Message message = messageWrapper.getMessage();

        log.trace(
                "Message with id {} handled by {}",
                message.getId(),
                messageWrapper.getHandlerId());

        handleMessage(message);
    }

    private void handleMessage(final Message message) {

        final var completionSignal = new CountDownLatch(1);

        log.trace(
                "Message inserted into pipeline from consume coordinator is {}",
                new String(message.getData()));

        consumer
                .apply(message)
                .thenComposeAsync(result -> {

                    if (!isArchivalEnabled) {
                        return onConsume
                                .accept(message, false)
                                .thenApply(__ -> result);
                    } else {

                        result.getProjection()
                                .thenAccept(__ -> {
                                    log.trace(
                                            "Marking message for checkpointing {}",
                                            message.getId());
                                    onConsume.accept(message, false);
                                });

                        return CompletableFuture.completedFuture(result);
                    }
                })
                .thenAccept(result -> {

                    if (result.isCancelled()) {
                        onCancel.invoke();
                    }

                })
                .exceptionally(ex -> {

                    log.error(
                            "Fatal! The execution should never have reached here. The message won't be marked for checkpointing.",
                            ex);

                    onError
                            .apply(message, ex)
                            .map(e -> {
                                throw new ConsumeException(e);
                            });

                    return null;
                })
                .whenComplete((__, ___) -> {
                    log.trace("Completing message");
                    completionSignal.countDown();
                });

        try {

            log.trace("Waiting on message");
            completionSignal.await();
            log.trace("Completing event handler");

        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();
            log.error(
                    "Failed to wait on the completion message because it was interrupted",
                    ex);
        }
    }

    public boolean isProcessAsync() {
        return processAsync;
    }

    public int getParallelismFactor() {
        return parallelismFactor;
    }

    public boolean isMultiProducer() {
        return isMultiProducer;
    }

    public void dispose() {

        if (this.disruptorWrapper != null) {
            disruptorWrapper.dispose();
        }
    }

    public static class ConsumeCoordinatorBuilder {

        private final Function<Message, CompletableFuture<ConsumeResult>> consumer;

        private BiFutureConsumer<Message, Boolean> onConsume;
        private BiFunction<Message, Throwable, Optional<Throwable>> onError;
        private Action onCancel;
        private int bufferSize;
        private boolean isMultiProducer;
        private boolean processAsync;
        private boolean isArchivalEnabled;
        private String threadName;
        private String pipelineName;
        private MapSelector selector;
        private int parallelismFactor;

        public ConsumeCoordinatorBuilder(
                final Function<Message, CompletableFuture<ConsumeResult>> consumer) {

            this.consumer = consumer;

            onConsume = (message, forced) ->
                    CompletableFuture.completedFuture(true);

            onError = (message, throwable) ->
                    Optional.empty();

            onCancel = Action.NOTHING;

            bufferSize = 1024;
            isMultiProducer = false;
            processAsync = false;
            isArchivalEnabled = false;

            threadName =
                    "ConsumeCoordinator-" +
                            UUIDUtil.hashFromNewUUID(5);

            pipelineName = "Undefined";

            selector = MapSelector.TRUE_SELECTOR;

            parallelismFactor = 1;
        }

        public ConsumeCoordinatorBuilder withOnConsume(
                final BiFutureConsumer<Message, Boolean> onConsume) {
            this.onConsume = onConsume;
            return this;
        }

        public ConsumeCoordinatorBuilder withOnError(
                final BiFunction<Message, Throwable, Optional<Throwable>> onError) {
            this.onError = onError;
            return this;
        }

        public ConsumeCoordinatorBuilder withOnCancel(final Action onCancel) {
            this.onCancel = onCancel;
            return this;
        }

        public ConsumeCoordinatorBuilder withBufferSize(final int bufferSize) {
            this.bufferSize = bufferSize;
            return this;
        }

        public ConsumeCoordinatorBuilder withMultiProducer(final boolean isMultiProducer) {
            this.isMultiProducer = isMultiProducer;
            return this;
        }

        public ConsumeCoordinatorBuilder withProcessAsync(final boolean processAsync) {
            this.processAsync = processAsync;
            return this;
        }

        public ConsumeCoordinatorBuilder withArchivalEnabled(final boolean isArchivalEnabled) {
            this.isArchivalEnabled = isArchivalEnabled;
            return this;
        }

        public ConsumeCoordinatorBuilder withThreadName(final String threadName) {
            this.threadName = threadName;
            return this;
        }

        public ConsumeCoordinatorBuilder withPipelineName(final String pipelineName) {
            this.pipelineName = pipelineName;
            return this;
        }

        public ConsumeCoordinatorBuilder withSelector(final MapSelector selector) {
            this.selector = selector;
            return this;
        }

        public ConsumeCoordinatorBuilder withParallelismFactor(final int parallelismFactor) {
            this.parallelismFactor = parallelismFactor;
            return this;
        }
        public ConsumeCoordinator build() {
            return new ConsumeCoordinator(
                    consumer,
                    onConsume,
                    onError,
                    onCancel,
                    bufferSize,
                    processAsync,
                    isArchivalEnabled,
                    isMultiProducer,
                    threadName,
                    pipelineName,
                    selector,
                    parallelismFactor);
        }
    }

    public static class MessageWrapper {

        private String partitionId;
        private Message message;
        private String handlerId;

        public String getPartitionId() {
            return partitionId;
        }

        public MessageWrapper setPartitionId(final String partitionId) {
            checkNotNull(partitionId, "Partition id cannot be null");
            this.partitionId = partitionId;
            return this;
        }

        public Message getMessage() {
            return message;
        }

        public MessageWrapper setMessage(Message message) {
            this.message = message;
            return this;
        }

        public String getHandlerId() {
            return handlerId;
        }

        public MessageWrapper setHandlerId(String handlerId) {
            this.handlerId = handlerId;
            return this;
        }
    }
}
