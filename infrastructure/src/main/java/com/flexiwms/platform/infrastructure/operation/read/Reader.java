package com.flexiwms.platform.infrastructure.operation.read;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.OperationLogger;
import com.flexiwms.platform.infrastructure.operation.OperationType;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.tracing.Tracer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import static com.flexiwms.platform.infrastructure.operation.OperationConstants.READER_GROUP;
import static com.flexiwms.platform.infrastructure.operation.OperationConstants.READER_MANY_GROUP;
import static com.flexiwms.platform.infrastructure.operation.OperationConstants.READ_ELAPSED_TIME;
import static com.flexiwms.platform.infrastructure.operation.OperationConstants.READ_MANY_ELAPSED_TIME;
import static com.flexiwms.platform.infrastructure.utils.MeasureUtil.withMeasure;

public final class Reader {

    private static final Logger log = LogManager.getLogger(Reader.class);

    private static final OperationLogger operationLogger =
            new OperationLogger(OperationType.READ);

    private Reader() {
    }

    /**
     * @param definition Resource definition to read from
     * @return Result returned by read function of the given resource
     * @throws UnsupportedOperationException when the resource has no operations implemented
     */
    public static CompletableFuture<ReadResult> read(
            ReadProperties properties,
            ResourceDefinition definition) {
        final var context = Tracer.followOrStartSpan();
        context.apply();
        return read(context, properties, definition)
                .whenComplete((r, ex) -> context.dispose());
    }

    /**
     * @param definition Resource definition to read from
     * @param context    Operation Context used to link the thread context
     * @return Result returned by read function of the given resource
     * @throws UnsupportedOperationException when the resource has no operations implemented
     */
    public static CompletableFuture<ReadResult> read(
            final OperationContext context,
            final ReadProperties properties,
            final ResourceDefinition definition) {

        context.apply();

        final var operations =
                ResourceRegistry.getOperations(definition.getClass())
                        .orElseThrow(() -> new UnsupportedOperationException(
                                String.format(
                                        "Operations are not implemented for resource %s",
                                        definition.getClass().getName())));

        final var name = Strings.isNullOrEmpty(properties.getName())
                ? context.getOperationHandlerName()
                : properties.getName();

        final var operation =
                (BiFutureFunction<ResourceDefinition, OperationContext, ReadResult>) (def, ctx) -> {
                    ctx.apply();
                    log.debug("Read started");
                    return operations.read(properties.getReadInfo(), def);
                };

        final var readOperation =
                (Supplier<CompletableFuture<ReadResult>>) () ->
                        withMeasure(operation, READER_GROUP, READ_ELAPSED_TIME, name)
                                .apply(definition, context)
                                .thenApplyAsync(readResult -> {
                                    context.apply();
                                    log.debug("Read completed");
                                    readResult
                                            .getResult()
                                            .ifPresent(message ->
                                                    operationLogger
                                                            .getLogger(definition.getScheme())
                                                            .trace(
                                                                    "Read from source={} message={}",
                                                                    definition::getIdentifier,
                                                                    message::toString));
                                    return readResult;
                                });

        return properties
                .getRetryPolicy()
                .execute(context, readOperation);
    }

    public static CompletableFuture<ReadManyResult> readMany(
            final OperationContext context,
            final ReadProperties properties,
            final ResourceDefinition definition) {

        context.apply();

        final var operations =
                ResourceRegistry.getOperations(definition.getClass())
                        .orElseThrow(() -> new UnsupportedOperationException(
                                String.format(
                                        "Operations are not implemented for resource %s",
                                        definition.getClass().getName())));

        final var name = Strings.isNullOrEmpty(properties.getName())
                ? context.getOperationHandlerName()
                : properties.getName();

        final var operation =
                (BiFutureFunction<ResourceDefinition, OperationContext, ReadManyResult>) (def, ctx) -> {
                    ctx.apply();
                    log.debug(() -> "Read Many started");
                    return operations.readMany(properties.getReadInfo(), def);
                };

        final var readOperation =
                (Supplier<CompletableFuture<ReadManyResult>>) () ->
                        withMeasure(operation, READER_MANY_GROUP, READ_MANY_ELAPSED_TIME, name)
                                .apply(definition, context)
                                .thenApplyAsync(readManyResult -> {
                                    context.apply();
                                    log.debug(() -> "Read Many completed");
                                    readManyResult
                                            .getResults()
                                            .forEach(message ->
                                                    operationLogger
                                                            .getLogger(definition.getScheme())
                                                            .trace(
                                                                    "Read from source={} message={}",
                                                                    definition::getIdentifier,
                                                                    message::toString));
                                    return readManyResult;
                                });

        return properties
                .getRetryPolicy()
                .execute(context, readOperation);
    }
}
