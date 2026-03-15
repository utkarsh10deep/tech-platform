package com.flexiwms.platform.infrastructure.operation.write;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.operation.OperationConstants;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.OperationLogger;
import com.flexiwms.platform.infrastructure.operation.OperationType;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.tracing.CorrelationId;
import com.flexiwms.platform.infrastructure.tracing.Tracer;
import com.flexiwms.platform.infrastructure.utils.DateTimeUtil;
import com.flexiwms.platform.infrastructure.utils.HashingUtil;
import com.flexiwms.platform.infrastructure.utils.MetricsUtil;
import com.flexiwms.platform.infrastructure.utils.ProjectionMessageEnricher;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static com.flexiwms.platform.infrastructure.operation.OperationContext.IS_ARCHIVAL_ENABLED;
import static com.flexiwms.platform.infrastructure.operation.OperationContext.CONSUMED_MESSAGE_ID;
import static com.flexiwms.platform.infrastructure.utils.MeasureUtil.withMeasure;

public final class Writer {

    private static final Logger log;
    private static final OperationLogger operationLogger;
    private static final WriteCoordinator coordinator;

    private static final String SEPARATOR = "-";
    private static final int MAX_MESSAGE_ID_LENGTH = 32;
    private static final String OUTGOING_MESSAGE_ID = "outgoing-message-id";
    private static final String OPERATIONS_NOT_IMPLEMENTED_MESSAGE =
            "Operations are not implemented for resource %s";

    static {
        log = LogManager.getLogger(Writer.class);
        coordinator = new WriteCoordinator();
        operationLogger = new OperationLogger(OperationType.WRITE);
    }

    private Writer() {
    }

    /**
     * @param definition Resource definition to write to
     * @param message Message to write to resource
     * @return Result returned by write function of the given resource
     * @throws UnsupportedOperationException when the resource has no operations implemented
     */
    public static CompletableFuture<Void> writeSafely(
            WriteProperties properties,
            ResourceDefinition definition,
            Message message) {

        return writeSafely(Tracer.followOrStartSpan(), properties, definition, message);
    }

    /**
     * @param definition Resource definition to write to
     * @param context Operation Context used to link the thread context
     * @param message Message to write to resource
     * @return Result returned by write function of the given resource
     */
    public static CompletableFuture<Void> writeSafely(
            OperationContext context,
            WriteProperties properties,
            ResourceDefinition definition,
            Message message) {

        return write(context, properties, definition, message)
                .thenAccept(r -> {
                    message.dispose();
                    context.dispose();
                });
    }

    public static CompletableFuture<WriteResult> write(
            final OperationContext context,
            final WriteProperties properties,
            final ResourceDefinition definition,
            final Message message) {

        context.apply();

        augmentMessage(definition, message, context, properties);
        addOutgoingMessagePropertyToOperationContext(context, message.getId());

        operationLogger
                .getLogger(definition.getScheme())
                .trace("Writing to sink={} message={}",
                        definition::getIdentifier,
                        message::toString);

        final var operations =
                ResourceRegistry.getOperations(definition.getClass())
                        .orElseThrow(() ->
                                new UnsupportedOperationException(
                                        String.format(
                                                OPERATIONS_NOT_IMPLEMENTED_MESSAGE,
                                                definition.getClass().getName())));

        final var writeOperation =
                (Supplier<CompletableFuture<WriteResult>>) () -> {

                    final var writeResult = new CompletableFuture<WriteResult>();
                    final var name =
                            Strings.isNullOrEmpty(properties.getName())
                                    ? context.getOperationHandlerName()
                                    : properties.getName();

                    final var operation =
                            (BiFutureFunction<Message, OperationContext, WriteResult>)
                                    (msg, ctx) -> {
                                        ctx.apply();
                                        log.trace("Write started");
                                        return operations.write(
                                                properties.getWriteInfo(),
                                                definition,
                                                msg);
                                    };

                    final Supplier<CompletableFuture<WriteResult>> writer =
                            () -> withMeasure(
                                    writeOutboundToProjection(context)
                                            ? ProjectionMessageEnricher.getInstance()
                                            .withEnrichProjectionMessage(
                                                    operation,
                                                    ProjectionMessageEnricher.OperationType.WRITE)
                                            : operation,
                                    OperationConstants.WRITER_GROUP,
                                    OperationConstants.WRITER_ELAPSED_TIME,
                                    name,
                                    BiFutureFunction.<Message, OperationContext, WriteResult>apply(
                                            message,
                                            context))
                                    .whenComplete((result, ex) -> {
                                        if (ex == null) {
                                            context.apply();
                                            log.trace("Write completed");
                                            writeResult.complete(result);
                                        } else {
                                            writeResult.completeExceptionally(ex);
                                        }
                                    });

                    try {
                        coordinator.publish(writer);
                    } catch (final Exception t) {
                        writeResult.completeExceptionally(t);
                    }

                    return writeResult;
                };

        return properties
                .getRetryPolicy()
                .execute(context, writeOperation);
    }

    public static CompletableFuture<WriteManyResult> writeMany(
            final OperationContext context,
            final WriteProperties properties,
            final ResourceDefinition definition,
            final List<Message> messages) {

        context.apply();

        final var name =
                Strings.isNullOrEmpty(properties.getName())
                        ? context.getOperationHandlerName()
                        : properties.getName();

        if (messages == null || messages.isEmpty()) {
            MetricsUtil.createAndIncrementCounterMetric(
                    OperationConstants.WRITE_OPERATION_FAILURE,
                    OperationConstants.OPERATION_FAILURE,
                    name);

            return CompletableFuture.completedFuture(
                    new WriteManyResult(Collections.emptyList(), Collections.emptyList()));
        }

        AtomicInteger index = new AtomicInteger();

        messages.forEach(m ->
                augmentMessageWithSecondaryMessageIdentifier(
                        definition,
                        m,
                        context,
                        properties,
                        "messageIdentifier" + SEPARATOR + index.getAndIncrement()));

        addOutgoingMessagePropertyToOperationContext(context, messages.get(0).getId());

        operationLogger
                .getLogger(definition.getScheme())
                .trace("Writing to sink={} message={}",
                        definition::getIdentifier,
                        messages::toString);

        final var operations =
                ResourceRegistry.getOperations(definition.getClass())
                        .orElseThrow(() ->
                                new UnsupportedOperationException(
                                        String.format(
                                                OPERATIONS_NOT_IMPLEMENTED_MESSAGE,
                                                definition.getClass().getName())));

        final var writeOperation =
                (Supplier<CompletableFuture<WriteManyResult>>) () -> {

                    final var writeResult = new CompletableFuture<WriteManyResult>();

                    final var operation =
                            (BiFutureFunction<List<Message>, OperationContext, WriteManyResult>)
                                    (msg, ctx) -> {
                                        ctx.apply();
                                        log.trace("Write started");
                                        return operations.writeMany(
                                                properties.getWriteInfo(),
                                                definition,
                                                msg);
                                    };

                    final Supplier<CompletableFuture<WriteManyResult>> writer =
                            () -> withMeasure(
                                    writeOutboundToProjection(context)
                                            ? ProjectionMessageEnricher.getInstance()
                                            .withEnrichProjectionMessage(
                                                    operation,
                                                    ProjectionMessageEnricher.OperationType.WRITE)
                                            : operation,
                                    OperationConstants.WRITER_GROUP,
                                    OperationConstants.WRITER_ELAPSED_TIME,
                                    name,
                                    BiFutureFunction.<List<Message>, OperationContext, WriteManyResult>apply(
                                            messages,
                                            context))
                                    .whenComplete((result, ex) -> {
                                        if (ex == null) {
                                            context.apply();
                                            log.trace("Write completed");
                                            writeResult.complete(result);
                                        } else {
                                            writeResult.completeExceptionally(ex);
                                        }
                                    });

                    try {
                        coordinator.publishWriteMany(writer);
                    } catch (final Exception t) {
                        writeResult.completeExceptionally(t);
                    }

                    return writeResult;
                };

        return properties
                .getRetryPolicy()
                .execute(context, writeOperation);
    }

    public static CompletableFuture<WriteResult> writeToProjectionBuffer(
            final Message message,
            final OperationContext context,
            final ResourceDefinition definition) {

        final var operations =
                ResourceRegistry.getOperations(definition.getClass())
                        .orElseThrow(() ->
                                new UnsupportedOperationException(
                                        String.format(
                                                OPERATIONS_NOT_IMPLEMENTED_MESSAGE,
                                                definition.getClass().getName())));

        final var writeResult = new CompletableFuture<WriteResult>();

        final var operation =
                (BiFutureFunction<Message, OperationContext, WriteResult>) (msg, ctx) -> {

                    ctx.apply();

                    log.trace(
                            "Writing {} message with id {} to projection sink {}",
                            () -> "ARCHIVAL",
                            msg::getId,
                            definition::getUri);

                    return operations
                            .write(WriteProperties.EMPTY.getWriteInfo(), definition, msg)
                            .whenComplete((r, ex) -> {
                                ctx.apply();

                                if (ex != null) {
                                    log.error(
                                            "Write to projection topic failed {} with error {}",
                                            msg::getId,
                                            ex::getMessage);
                                } else {
                                    log.trace("Success writing to archival sink");
                                }

                                msg.dispose();
                                ctx.dispose();

                                writeResult.complete(WriteResult.EMPTY);
                            });
                };

        try {
            coordinator.publish(() -> operation.apply(message, context));
        } catch (final Exception t) {
            writeResult.completeExceptionally(t);
        }

        return writeResult;
    }

    private static void augmentMessage(
            final ResourceDefinition definition,
            final Message message,
            final OperationContext operationContext,
            final WriteProperties properties) {

        String messageIdentifier = "";
        augmentMessageWithSecondaryMessageIdentifier(
                definition,
                message,
                operationContext,
                properties,
                messageIdentifier);
    }

    private static void augmentMessageWithSecondaryMessageIdentifier(
            final ResourceDefinition definition,
            final Message message,
            final OperationContext operationContext,
            final WriteProperties properties,
            final String messageIdentifier) {

        int hashLength =
                messageIdentifier.isBlank()
                        ? MAX_MESSAGE_ID_LENGTH
                        : MAX_MESSAGE_ID_LENGTH - messageIdentifier.length() - 1;

        final var isGenerateMessageId = properties.getGenerateMessageId();

        if (isGenerateMessageId &&
                !Strings.isNullOrEmpty(
                        operationContext.getProperty(CONSUMED_MESSAGE_ID))) {

            final var name =
                    Strings.isNullOrEmpty(properties.getName())
                            ? operationContext.getOperationHandlerName()
                            : properties.getName();

            final var newMessageId =
                    HashingUtil.computeHashFixedLength(
                            operationContext.getProperty(CONSUMED_MESSAGE_ID)
                                    + name,
                            hashLength)
                            + messageIdentifier;

            message.setId(newMessageId);
        }

        message.getTraceInfo()
                .setTraceId(CorrelationId.getTraceId())
                .setParentId(CorrelationId.getSpanId());

        message.addMetadata(operationContext.getPropagatedProperties());

        message.getOperationInfo()
                .setOperationName(definition.getIdentifier())
                .setHostName(Settings.getInstance().getHostName())
                .setProducerName(Settings.getInstance().getAppName())
                .setTimestamp(
                        DateTimeUtil.getDefault().equals(message.getTimestamp())
                                ? DateTimeUtil.getUtcNow()
                                : message.getTimestamp());
    }

    private static void addOutgoingMessagePropertyToOperationContext(
            OperationContext context,
            String messageId) {

        context.addProperty(OUTGOING_MESSAGE_ID, messageId);
    }

    private static boolean writeOutboundToProjection(final OperationContext ctx) {
        return ctx.getProperty(IS_ARCHIVAL_ENABLED) != null
                && (Boolean) ctx.getProperty(IS_ARCHIVAL_ENABLED);
    }
}
