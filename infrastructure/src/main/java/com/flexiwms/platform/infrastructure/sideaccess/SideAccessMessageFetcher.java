package com.flexiwms.platform.infrastructure.sideaccess;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.exceptions.SideAccessException;
import com.flexiwms.platform.infrastructure.exceptions.SideAccessMessageFetchException;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.headers.PlatformOperationHeaders;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.operation.write.Writer;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.flexiwms.platform.infrastructure.sideaccess.common.KeyValuePreserver;
import com.flexiwms.platform.infrastructure.sideaccess.common.ReplayMessageRequest;
import com.flexiwms.platform.infrastructure.tracing.Tracer;
import com.flexiwms.platform.infrastructure.tracing.headers.PlatformTraceHeaders;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static com.flexiwms.platform.infrastructure.sideaccess.common.Constants.SESSION_ID_HEADER_KEY;

public class SideAccessMessageFetcher {

    private static final Logger log = LogManager.getLogger(SideAccessMessageFetcher.class);
    private final ResourceDefinition messageProcessorHttpDefinition;
    private final WriteProperties initiationWriteProperties;
    private final WriteProperties fetchMessageWriteProperties;
    private final OperationContext context;
    private final ReplayMessageRequest replayMessageRequest;

    public SideAccessMessageFetcher(String sourceUri) {
        String messageProcessorAddress = Configuration.getMessageProcessorAddress();
        this.messageProcessorHttpDefinition = ResourceFactory.parse(messageProcessorAddress + "/?method=POST");
        this.initiationWriteProperties = new WriteProperties
                .WritePropertiesBuilder()
                .withName(messageProcessorHttpDefinition.getIdentifier())
                .withRetryPolicy(
                        new RetryPolicy.FiniteRetry(
                                new RetryPolicy.LinearBackoff(Duration.of(5, ChronoUnit.SECONDS)),
                                5))
                .build();
        this.fetchMessageWriteProperties = new WriteProperties
                .WritePropertiesBuilder()
                .withName(messageProcessorHttpDefinition.getIdentifier())
                .withRetryPolicy(RetryPolicy.NONE)
                .build();
        this.context = Tracer.startSpan();
        this.replayMessageRequest = new ReplayMessageRequest();
        replayMessageRequest.setSourceUri(sourceUri);
    }

    public void close() {
        context.dispose();
    }

    public void initiateRemoteConsumption() throws ExecutionException, InterruptedException, SideAccessException {
        var writeResultCompletableFuture = writeToMessageProcessor(initiationWriteProperties);
        var writeResult = writeResultCompletableFuture.get();

        if (!writeResult.getMetadata().containsKey(SESSION_ID_HEADER_KEY)) {
            throw new SideAccessMessageFetchException(replayMessageRequest.getSourceUri());
        }

        var sessionId = (String) writeResult.getMetadata().get(SESSION_ID_HEADER_KEY);
        replayMessageRequest.setOperationId(sessionId);
    }

    public Message getNextMessageFromDeadLetter() throws SideAccessMessageFetchException {
        log.debug("Attempting to get next message from message-processor");
        WriteResult writeResult;
        try {
            var writeResultCompletableFuture = writeToMessageProcessor(fetchMessageWriteProperties);
            writeResult = writeResultCompletableFuture.get();
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new SideAccessMessageFetchException("Interrupted while writing to message-processor. Error message: " + ie.getMessage());
        } catch (Exception ex) {
            throw new SideAccessMessageFetchException("Exception when writing to message-processor. Error message: " + ex.getMessage());
        }

        Map<String, Object> unpackedMetadata = extractMetadata(writeResult);

        if (unpackedMetadata == null || unpackedMetadata.isEmpty()) {
            throw new SideAccessMessageFetchException("No metadata found for message received from message-processor");
        }

        final var message = MessagePool
                .getInstance()
                .get()
                .addMetadata(unpackedMetadata)
                .setData(writeResult.getData());

        try {
            final var traceableMessage = new SideAccessTraceableMessage();
            traceableMessage.addHeadersIntoMessage(message, PlatformTraceHeaders.getInstance(), PlatformOperationHeaders.getInstance(), Collections.emptyMap());
        } catch (Exception ex) {
            message.dispose();
            throw new SideAccessMessageFetchException("Failed to add headers to message. Error message: " + ex.getMessage() + " Cause: " + ex.getCause());
        }
        return message;
    }

    static Map<String, Object> extractMetadata(WriteResult writeResult) {
        Map<String, Object> unpackedMetadata;
        try {
            var keyValue = new KeyValuePreserver.Decoder(writeResult);
            unpackedMetadata = keyValue.getAsMap();
        } catch (Exception ex) {
            throw new SideAccessMessageFetchException("Exception when unpacking message headers. Error message: " + ex.getMessage());
        }

        return unpackedMetadata;
    }

    private CompletableFuture<WriteResult> writeToMessageProcessor(WriteProperties writeProperties) {
        var replayConfigJson = JsonHelper.getInstance().serializeToBytes(replayMessageRequest);
        Message message = new Message()
                .setTimestamp(DateTimeUtil.getUtcNow())
                .setData(replayConfigJson)
                .addMetadata("Content-type", "application/json");
        return Writer.write(context, writeProperties, messageProcessorHttpDefinition, message)
                .whenComplete((WriteResult x, Throwable ex) -> {
                    if (ex == null) {
                        log.debug("Write to message-processor completed without exception");
                    } else {
                        log.debug("Write to message-processor completed with exception: {}", ex::getMessage);
                    }
                });
    }

    public String getOperationId() {
        return replayMessageRequest.getOperationId();
    }

    public String getSourceUri() {
        return replayMessageRequest.getSourceUri();
    }
}
