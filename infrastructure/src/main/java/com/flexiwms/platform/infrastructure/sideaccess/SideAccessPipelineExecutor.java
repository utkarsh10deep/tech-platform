package com.flexiwms.platform.infrastructure.sideaccess;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.ConsumeException;
import com.flexiwms.platform.infrastructure.exceptions.PipelineNotFoundException;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

public class SideAccessPipelineExecutor {

    private static final Logger log = LogManager.getLogger(SideAccessPipelineExecutor.class);
    private static final long MESSAGE_EXECUTION_TIME_OUT_SECONDS = 180;

    private long numberOfExecutions;
    private final String pipelineName;

    public SideAccessPipelineExecutor(String pipelineName) {
        numberOfExecutions = 0;
        this.pipelineName = pipelineName;
    }

    public long getNumberOfExecutions() {
        return numberOfExecutions;
    }

    public String executePipeline(Message message) {
        numberOfExecutions++;
        log.debug("Execution {} via side access initiated for pipeline {} with message {}", numberOfExecutions, pipelineName, message.getId());

        var consumer = SideAccessRegistration.globalNameToPipelineMap.get(pipelineName);
        if (consumer == null) {
            return new PipelineNotFoundException(pipelineName).toString();
        } else {
            return handleMessage(pipelineName, message, consumer);
        }
    }

    private String handleMessage(
            String pipelineName,
            final Message message,
            Function<Message, CompletableFuture<ConsumeResult>> consumer) {

        AtomicReference<String> resultingError = new AtomicReference<>(null);
        final var completionSignal = new CountDownLatch(1);

        log.trace("Message inserted into the pipeline from side access is {}", () -> new String(message.getData()));

        consumer.apply(message)
                .exceptionally(ex -> {
                    resultingError.set("Fatal error while executing pipeline via side access! The execution should never have reached here. " + ex);
                    throw new ConsumeException(ex);
                })
                .whenComplete((result, ex) -> {
                    log.trace("Completing message");
                    completionSignal.countDown();
                });

        try {
            completionSignal.await();
        } catch (final InterruptedException ex) {
            log.error("Failed to wait on the completion message because it was interrupted", ex);
            Thread.currentThread().interrupt();
        }

        try {
            log.trace("Waiting on message");
            if (!completionSignal.await(MESSAGE_EXECUTION_TIME_OUT_SECONDS, TimeUnit.SECONDS)) {
                return "Await timed out while waiting for completion of pipeline " + pipelineName + " for message " + message.getId();
            }
            log.trace("Completing event handler");
        } catch (InterruptedException e) {
            log.error("Failed to wait on the completion of message during execution via side access because it was interrupted. Pipeline {} message {}", pipelineName, message.getId(), e);
            Thread.currentThread().interrupt();
        }

        return resultingError.get();
    }
}
