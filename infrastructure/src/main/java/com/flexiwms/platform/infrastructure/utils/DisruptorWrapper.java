package com.flexiwms.platform.infrastructure.utils;

import com.lmax.disruptor.BlockingWaitStrategy;
import com.lmax.disruptor.EventFactory;
import com.lmax.disruptor.EventHandler;
import com.lmax.disruptor.ExceptionHandler;
import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.WaitStrategy;
import com.lmax.disruptor.dsl.Disruptor;
import com.lmax.disruptor.dsl.ProducerType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Optional;

import static com.google.common.base.Preconditions.checkNotNull;

public final class DisruptorWrapper<T> {

    private final String name;
    private final DisruptorAttributes disruptorAttributes;
    private final Disruptor<T> disruptor;
    private final Logger log = LogManager.getLogger(DisruptorWrapper.class);
    private final RingBuffer<T> localRingBuffer;

    private DisruptorWrapper(final String threadName,
                             final String disruptorName,
                             final DisruptorAttributes disruptorAttributes,
                             final EventFactory<T> eventFactory,
                             final List<EventHandler<T>> eventHandlers,
                             final Optional<ExceptionHandler<T>> exceptionHandler) {

        this.name = disruptorName;

        this.disruptorAttributes = disruptorAttributes == null
                ? DisruptorAttributes.create()
                : (DisruptorAttributes) disruptorAttributes.clone();

        WaitStrategy waitStrategy = this.disruptorAttributes.waitStrategy
                .orElse(new BlockingWaitStrategy());

        this.disruptor = new Disruptor<>(
                eventFactory,
                this.disruptorAttributes.ringBufferSize,
                new DaemonThreadFactory(threadName),
                this.disruptorAttributes.producerType,
                waitStrategy
        );

        exceptionHandler.ifPresent(this.disruptor::setDefaultExceptionHandler);

        for (int count = 0; count < eventHandlers.size(); count++) {
            this.disruptor.handleEventsWith(eventHandlers.get(count));
        }

        this.localRingBuffer = this.disruptor.start();

        log.info("Disruptor {}, Attributes {}, EventHandlerSize {}.",
                () -> this.name,
                this.disruptorAttributes::toString,
                eventHandlers::size);

        DisruptorRegistry.getInstance().putDisruptorInRegistry(
                this.name,
                this.localRingBuffer,
                this.disruptorAttributes.getProducerType(),
                waitStrategy,
                eventHandlers.size()
        );
    }

    public static <T> DisruptorWrapper<T> create(final String threadName,
                                                 final String disruptorName,
                                                 final DisruptorAttributes disruptorAttributes,
                                                 final EventFactory<T> eventFactory,
                                                 final List<? extends EventHandler<T>> eventHandlers,
                                                 final Optional<ExceptionHandler<T>> exceptionHandler) {

        checkNotNull(threadName, "Disruptor thread factory name is null");
        checkNotNull(disruptorName, "Disruptor name is null");
        checkNotNull(eventFactory, "Disruptor event factory is null");
        checkNotNull(eventHandlers, "Disruptor event handler is null");

        return new DisruptorWrapper<>(
                threadName,
                disruptorName,
                disruptorAttributes,
                eventFactory,
                (List<EventHandler<T>>) eventHandlers,
                exceptionHandler
        );
    }

    public RingBuffer<T> getLocalRingBuffer() {
        return localRingBuffer;
    }

    public void dispose() {
        if (disruptor != null) {
            disruptor.shutdown();
        }
    }

    public static class DisruptorAttributes implements Cloneable {

        private int ringBufferSize;
        private ProducerType producerType;
        private Optional<WaitStrategy> waitStrategy;

        public DisruptorAttributes() {
            this.ringBufferSize = 1024;
            this.producerType = ProducerType.SINGLE;
            this.waitStrategy = Optional.empty();
        }

        public static DisruptorAttributes create() {
            return new DisruptorAttributes();
        }

        public int getRingBufferSize() {
            return ringBufferSize;
        }

        public DisruptorAttributes setRingBufferSize(int ringBufferSize) {
            this.ringBufferSize = ringBufferSize;
            return this;
        }

        public ProducerType getProducerType() {
            return producerType;
        }

        public DisruptorAttributes setProducerType(ProducerType producerType) {
            this.producerType = producerType;
            return this;
        }

        public Optional<WaitStrategy> getWaitStrategy() {
            return waitStrategy;
        }

        public DisruptorAttributes setWaitStrategy(Optional<WaitStrategy> waitStrategy) {
            this.waitStrategy = waitStrategy;
            return this;
        }

        @Override
        public Object clone() {
            DisruptorAttributes disruptorAttributes;
            try {
                disruptorAttributes = (DisruptorAttributes) super.clone();
            } catch (CloneNotSupportedException e) {
                throw new InternalError("Exception when Disruptor Attributes are cloned!");
            }

            disruptorAttributes.ringBufferSize = ringBufferSize;
            disruptorAttributes.producerType = producerType;
            disruptorAttributes.waitStrategy = waitStrategy;

            return disruptorAttributes;
        }

        @Override
        public String toString() {
            return "[RingBufferSize=" + ringBufferSize +
                    ", producerType=" + producerType +
                    ", waitStrategy=" +
                    waitStrategy.orElse(new BlockingWaitStrategy())
                            .getClass()
                            .getSimpleName() +
                    "]";
        }
    }
}
