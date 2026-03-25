package com.flexiwms.platform.infrastructure.operation.write;

import com.flexiwms.platform.infrastructure.exceptions.BasicDisruptorExceptionHandler;
import com.flexiwms.platform.infrastructure.utils.DisruptorWrapper;
import com.lmax.disruptor.BlockingWaitStrategy;
import com.lmax.disruptor.EventHandler;
import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.dsl.ProducerType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

final class WriteCoordinator {

    private boolean async;
    private RingBuffer<WriteWrapper> ringBuffer;
    private static final Logger log = LogManager.getLogger(WriteCoordinator.class);

    WriteCoordinator() {
    }

    WriteCoordinator(final int bufferSize,
                     final boolean async,
                     final String threadName,
                     final String disruptorName) {

        this.async = async;

        if (async) {
            setupDisruptor(bufferSize, threadName, disruptorName);
        }
    }

    private void setupDisruptor(final int size,
                                final String threadName,
                                final String disruptorName) {

        // TODO: When we have the configuration module ready see how we can make the wait strategy configurable
        DisruptorWrapper.DisruptorAttributes disruptorAttributes =
                DisruptorWrapper.DisruptorAttributes.create()
                        .setProducerType(ProducerType.MULTI)
                        .setRingBufferSize(size)
                        .setWaitStrategy(Optional.of(new BlockingWaitStrategy()));

        List<EventHandler<WriteWrapper>> handlers =
                List.of((writerWrapper, l, b) -> eventHandler(writerWrapper));

        DisruptorWrapper<WriteWrapper> disruptorWrapper =
                DisruptorWrapper.create(
                        threadName,
                        disruptorName,
                        disruptorAttributes,
                        WriteWrapper::new,
                        handlers,
                        Optional.of(new BasicDisruptorExceptionHandler<>()));

        ringBuffer = disruptorWrapper.getLocalRingBuffer();
    }

    public void publish(final Supplier<CompletableFuture<WriteResult>> writer) {
        if (!async) {
            handleWrite(writer).join();
        } else {
            long sequenceId = ringBuffer.next();
            try {
                WriteWrapper writerWrapper = ringBuffer.get(sequenceId);
                writerWrapper.setWriter(writer);
            } finally {
                ringBuffer.publish(sequenceId);
            }
        }
    }

    public void publishWriteMany(final Supplier<CompletableFuture<WriteManyResult>> writer)
            throws ExecutionException, InterruptedException {

        if (!async) {
            handleWriteMany(writer.get());
        } else {

            // TODO This needs refinement (ordering vs splitting batch across handlers)
            final var manyResult = writer.get().join();
            manyResult.getSuccessResults().forEach(item -> {
                long sequenceId = ringBuffer.next();
                try {
                    WriteWrapper writerWrapper = ringBuffer.get(sequenceId);
                    writerWrapper.setWriter(
                            () -> CompletableFuture.completedFuture(item.getWriteManyResultItem()));
                } finally {
                    ringBuffer.publish(sequenceId);
                }
            });

            manyResult.getFailedResults().forEach(item -> {
                long sequenceId = ringBuffer.next();
                try {
                    WriteWrapper writerWrapper = ringBuffer.get(sequenceId);
                    final Exception ex = item.getException();
                    writerWrapper.setWriter(
                            () -> ex != null
                                    ? CompletableFuture.failedFuture(ex)
                                    : CompletableFuture.completedFuture(item.getWriteManyResultItem()));
                } finally {
                    ringBuffer.publish(sequenceId);
                }
            });
        }
    }

    private void eventHandler(WriteWrapper writerWrapper) {
        log.trace(() -> "Executing event from the write buffer");

        // The join() here is added to ensure in-order that the disruptor's thread completes the operation
        // before it goes and picks up the next event thereby ensuring the inorder execution of events.
        handleWrite(writerWrapper.getWriter())
                .thenAccept(__ ->
                        log.trace(() -> "Completed execution from write buffer"))
                .join();
    }

    private CompletableFuture<WriteResult> handleWrite(
            Supplier<CompletableFuture<WriteResult>> writer) {
        return writer.get();
    }

    private void handleWriteMany(CompletableFuture<WriteManyResult> writer) {
        writer.join();
    }
}