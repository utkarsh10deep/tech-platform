package com.flexiwms.platform.infrastructure.operation;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeFailure;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.operation.write.Writer;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.flexiwms.platform.infrastructure.utils.MetricsUtil;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.concurrent.CompletableFuture;

public class DeadLetterWriter {

    private static final Logger log = LogManager.getLogger(DeadLetterWriter.class);

    private DeadLetterWriter() {
        throw new UnsupportedOperationException("Static member Utility class, can't be instantiated");
    }

    public static Message getConsumeFailureMessage(ConsumeFailure failure) {
        var payload = JsonHelper.getInstance().serializeToBytes(failure);
        return MessagePool.getInstance().get()
                .setId(UUIDUtil.newUUIDWithoutDashes())
                .setTimestamp(DateTimeUtil.getUtcNow())
                .setData(payload);
    }

    public record Context(
            String name,
            String source,
            String replayDestination,
            Throwable error,
            Boolean isSafeToLog,
            OperationContext operationContext) {
    }

    public static CompletableFuture<WriteResult> writeAsync(
            final Context deadLetterContext,
            final Message message,
            final ResourceDefinition deadLetterResource) {

        if (deadLetterResource == null) {
            log.error("DeadLetter resource is null. Attempt to dead letter failed");
            MetricsUtil.createAndIncrementCounterMetric(
                    OperationConstants.DEAD_LETTER_FAILURE,
                    OperationConstants.OPERATION_FAILURE,
                    deadLetterContext.name());
            return CompletableFuture.completedFuture(null);
        }

        final var consumeFailure = new ConsumeFailure(deadLetterContext);
        consumeFailure.setOriginalMessageFields(message);
        final var settings = Settings.getInstance();
        final var backOff =
                new RetryPolicy.LinearBackoff(Duration.ofMillis(settings.getDeadLetterRetryMillis()));
        final var retryPolicy =
                new RetryPolicy.FiniteRetry(backOff, settings.getDeadLetterRetryLimit());
        final var properties =
                new WriteProperties.WritePropertiesBuilder()
                        .withName(deadLetterContext.name())
                        .withRetryPolicy(retryPolicy)
                        .build();
        final var deadLetterMessage = getConsumeFailureMessage(consumeFailure);

        return Writer.write(
                        deadLetterContext.operationContext(),
                        properties,
                        deadLetterResource,
                        deadLetterMessage)
                .thenApply(result -> {
                    deadLetterMessage.dispose();
                    return result;
                }).handle((res, err) -> {
                    if (err != null) {
                        MetricsUtil.createAndIncrementCounterMetric(
                                OperationConstants.DEAD_LETTER_FAILURE,
                                OperationConstants.OPERATION_FAILURE,
                                deadLetterContext.name());

                        if (deadLetterContext.isSafeToLog()) {
                            final var logMessage =
                                    JsonHelper.getInstance().serializeToString(message);
                            log.error(
                                    "Error: Failed to write message to dead letter resource\nMessage: {}\nException: {}",
                                    logMessage,
                                    err);
                        } else {
                            log.error(
                                    "Error: Failed to write message to dead letter resource and message not safe to log\nException: ",
                                    err);
                        }
                    }
                    return res;
                }).exceptionally(ex -> {
                    // the message will be marked for checkpointing, without getting deadLettered!
                    log.error(
                            "Error: Failed to write message to dead letter resource\nException: {}",
                            () -> ex);
                    return WriteResult.EMPTY;
                });
    }

    public static WriteResult writeSync(
            final Context deadLetterContext,
            final Message message,
            final ResourceDefinition deadLetterResource) {

        return DeadLetterWriter.writeAsync(deadLetterContext, message, deadLetterResource).join();
    }

    public static WriteResult writeSync(
            final Context deadLetterContext,
            final byte[] data,
            final ResourceDefinition deadLetterResource) {

        Message message =
                MessagePool.getInstance()
                        .get()
                        .setId(UUIDUtil.newUUIDWithoutDashes())
                        .setName("")
                        .setData(data)
                        .setTimestamp(DateTimeUtil.getUtcNow())
                        .setVersion("1.0")
                        .setPartitionId(deadLetterContext.source());

        WriteResult writeResult = writeSync(deadLetterContext, message, deadLetterResource);
        message.dispose();
        return writeResult;
    }
}
