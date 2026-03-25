package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.OperationLogger;
import com.flexiwms.platform.infrastructure.operation.OperationType;
import com.flexiwms.platform.infrastructure.resources.ConsumableDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.tracing.Tracer;
import com.flexiwms.platform.infrastructure.utils.ProjectionMessageEnricher;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import static com.flexiwms.platform.infrastructure.operation.OperationContext.IS_ARCHIVAL_ENABLED;
import static com.flexiwms.platform.infrastructure.operation.OperationContext.OPERATION_HANDLER;
import static com.flexiwms.platform.infrastructure.operation.OperationContext.CONSUMED_MESSAGE_ID;

/**
 * Class that represents the operation of consuming from a source of data.
 * This is the only class that applications need to use to start up the consumption
 * without needing to understand the inner workings of how the individual resource
 * being consumed from works.
 */
public final class Consumer {

    private static final Logger log = LogManager.getLogger(Consumer.class);
    private static final OperationLogger operationLogger = new OperationLogger(OperationType.CONSUME);

    /**
     * Intentionally private. Applications should never need to instantiate this class.
     */
    private Consumer() {
    }

    public static <Decoded, Handled> ConsumeToken consume(final ConsumeProperties properties,
                                                          final ResourceDefinition resourceDefinition,
                                                          final BiFunction<Message, OperationContext, Optional<Decoded>> decoder,
                                                          final BiFutureFunction<Decoded, OperationContext, Optional<Handled>> handler,
                                                          final BiFutureFunction<Handled, OperationContext, ConsumeResult> interpreter) {

        if (resourceDefinition instanceof ConsumableDefinition consumableDefinition) {
            return consume(properties, consumableDefinition, decoder, handler, interpreter);
        } else {
            throw new IllegalArgumentException(
                    "Consumer error: resourceDefinition is not of type ConsumableDefinition.");
        }
    }

    public static <Decoded, Handled> ConsumeToken consume(final ConsumeProperties properties,
                                                          final ConsumableDefinition consumableDefinition,
                                                          final BiFunction<Message, OperationContext, Optional<Decoded>> decoder,
                                                          final BiFutureFunction<Decoded, OperationContext, Optional<Handled>> handler,
                                                          final BiFutureFunction<Handled, OperationContext, ConsumeResult> interpreter) {

        final var pipeline = buildPipeline(
                properties,
                Decoder.from(decoder),
                Handler.from(handler),
                Interpreter.from(interpreter)
        );
        return consumeToPipeline(properties, consumableDefinition, pipeline);
    }

    public static ConsumeToken consume(final ConsumeProperties properties,
                                       final ResourceDefinition resourceDefinition,
                                       final List<ConditionalConsumer> consumers) {

        if (resourceDefinition instanceof ConsumableDefinition consumableDefinition) {
            return consume(properties, consumableDefinition, consumers);
        } else {
            throw new IllegalArgumentException(
                    "Consumer error: resourceDefinition is not of type ConsumableDefinition.");
        }
    }

    public static ConsumeToken consume(final ConsumeProperties properties,
                                       final ConsumableDefinition consumableDefinition,
                                       final List<ConditionalConsumer> consumers) {

        final var operations =
                ResourceRegistry.getOperations(consumableDefinition.getClass())
                        .orElseThrow(() -> new UnsupportedOperationException(
                                String.format("Operations are not implemented for resource %s",
                                        consumableDefinition.getClass().getName())));

        log.debug("Starting to consume from {}", consumableDefinition::getIdentifier);

        final var failureBehavior = properties.getFailureBehavior();
        final var isArchivalEnabled = consumableDefinition.isArchivalEnabled();
        final var archivalSink = consumableDefinition.getArchivalSink();
        final var name = new StringBuilder(properties.getName());
        final var operationHandlerBuilderMap = new HashMap<Integer, String>();
        final var information = properties.getConsumeInfo();

        final var executions =
                consumers.stream()
                        .map(conditionalConsumer -> {
                            final var pipeline =
                                    Pipeline
                                            .from(conditionalConsumer.getConsumePipeline().toPipeline(properties))
                                            .withMeasure(name.toString())
                                            .withFailureBehavior(
                                                    failureBehavior,
                                                    name.toString(),
                                                    consumableDefinition.getIdentifier(),
                                                    consumableDefinition.getReplayDestination()
                                                            .orElse(ConsumeFailure.NO_REPLAY_DESTINATION_INDICATOR))
                                            .withBookmarkProjectionMessage(
                                                    archivalSink,
                                                    ProjectionMessageEnricher::getInstance);

                            operationHandlerBuilderMap.put(
                                    pipeline.hashCode(),
                                    name.append(pipeline.hashCode()).toString()
                            );

                            return (Function<Message, Pipeline>) message -> {
                                if (conditionalConsumer.getPredicate().test(message)) {
                                    return pipeline;
                                } else {
                                    return Pipeline.noop();
                                }
                            };
                        })
                        .toList();

        return operations.consume(information, consumableDefinition, message -> {
            log.debug(() -> "Consume message started");

            operationLogger
                    .getLogger(consumableDefinition.getScheme())
                    .trace("Consumed from source={} message={}",
                            consumableDefinition::getIdentifier,
                            message::toString);

            final var results = new ArrayList<CompletableFuture<ConsumeResult>>();

            executions.stream()
                    .map(messagePipeline -> messagePipeline.apply(message))
                    .forEach(pipeline -> {
                        final var context = createContext(message, properties);

                        context.addAdditionalTrace(
                                OPERATION_HANDLER,
                                operationHandlerBuilderMap.get(pipeline.hashCode()));
                        context.addProperty(CONSUMED_MESSAGE_ID, message.getId());
                        context.addProperty(IS_ARCHIVAL_ENABLED, isArchivalEnabled);
                        context.apply();

                        results.add(
                                pipeline.execute(message, context)
                                        .whenComplete((r, ex) -> {
                                            if (ex == null) {
                                                logStageCompletion(context, "Consume message");
                                                context.dispose();
                                            }
                                        })
                        );
                    });

            // TODO: This should not be sending back EMPTY. We need to somehow consolidate the results.
            return CompletableFuture.allOf(results.toArray(CompletableFuture[]::new))
                    .thenApply(__ -> {
                        var r = ConsumeResult.EMPTY;

                        if (isArchivalEnabled) {
                            var projectionFutures = results
                                    .stream()
                                    .map(CompletableFuture::join)
                                    .map(ConsumeResult::getProjection)
                                    .toArray(CompletableFuture[]::new);

                            CompletableFuture.allOf(projectionFutures)
                                    .thenAccept(___ -> r.getProjection().complete(true));
                        }

                        return r;
                    });
        });
    }

    private static OperationContext createContext(final Message message, final ConsumeProperties properties) {
        final var context = Tracer.startSpan(message.getTraceInfo());

        final var traceableHeaderFilter = properties.getTraceableHeaderFilter();
        for (final var entry : message.getMetadata().entrySet()) {
            if (traceableHeaderFilter.test(entry.getKey())) {
                context.addAdditionalTrace(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }

        return context;
    }

    public static ConsumeToken consume(final ConsumeProperties properties,
                                       final ResourceDefinition resourceDefinition,
                                       final BiFutureFunction<Message, OperationContext, Void> singleStage) {

        if (resourceDefinition instanceof ConsumableDefinition consumableDefinition) {
            return consume(properties, consumableDefinition, singleStage);
        } else {
            throw new IllegalArgumentException(
                    "Consumer error: resourceDefinition is not of type ConsumableDefinition.");
        }
    }

    public static ConsumeToken consume(final ConsumeProperties properties,
                                       final ConsumableDefinition consumableDefinition,
                                       final BiFutureFunction<Message, OperationContext, Void> singleStage) {

        final var pipeline = buildPipeline(properties, SingleStage.from(singleStage));
        return consumeToPipeline(properties, consumableDefinition, pipeline);
    }

    private static ConsumeToken consumeToPipeline(final ConsumeProperties properties,
                                                  final ConsumableDefinition consumableDefinition,
                                                  final Pipeline pipeline) {

        final var operations =
                ResourceRegistry.getOperations(consumableDefinition.getClass())
                        .orElseThrow(() -> new UnsupportedOperationException(
                                String.format("Operations are not implemented for resource %s",
                                        consumableDefinition.getClass().getName())));

        log.debug("Starting to consume from {}", consumableDefinition::getIdentifier);

        final var isArchivalEnabled = consumableDefinition.isArchivalEnabled();
        final var archivalSink = consumableDefinition.getArchivalSink();
        final var failureBehavior = properties.getFailureBehavior();
        final var name = properties.getName();

        final var execution =
                pipeline
                        .withMeasure(name)
                        .withFailureBehavior(
                                failureBehavior,
                                name,
                                consumableDefinition.getIdentifier(),
                                consumableDefinition.getReplayDestination()
                                        .orElse(ConsumeFailure.NO_REPLAY_DESTINATION_INDICATOR))
                        .withBookmarkProjectionMessage(
                                archivalSink,
                                ProjectionMessageEnricher::getInstance);

        final var information = properties.getConsumeInfo();

        return operations.consume(information, consumableDefinition, message -> {
            final var context = createContext(message, properties);

            context.addAdditionalTrace(OPERATION_HANDLER, name);
            context.addProperty(CONSUMED_MESSAGE_ID, message.getId());
            context.addProperty(IS_ARCHIVAL_ENABLED, isArchivalEnabled);
            context.apply();

            log.debug(() -> "Consume message started");

            operationLogger
                    .getLogger(consumableDefinition.getScheme())
                    .trace("Consumed from source={} message={}",
                            consumableDefinition::getIdentifier,
                            message::toString);

            return execution.execute(message, context)
                    .whenComplete((r, ex) -> {
                        logStageCompletion(context, "Consume message");
                        context.dispose();
                    });
        });
    }

    static <T> Pipeline buildPipeline(final ConsumeProperties properties,
                                      final SingleStage<T> singleStage) {
        return Pipeline.from(singleStageToPipeline(properties, singleStage));
    }

    // DO NOT make this public
    static <T> BiFutureFunction<Message, OperationContext, ConsumeResult> singleStageToPipeline(
            final ConsumeProperties properties,
            final SingleStage<T> singleStage) {

        final var singleStagePipeline =
                singleStage
                        .withPropertiesHeaders(properties.getPropertiesHeaderFilter())
                        .withPropagatedHeaders(properties.getPropagatedHeaderFilter())
                        .withFilter(properties.getFilter())
                        .withResult(properties.getCancellationSource())
                        .withProjectionEnrichment()
                        .withContext();

        return (message, context) ->
                singleStagePipeline.apply(message, context)
                        .whenComplete((r, ex) ->
                                logStageCompletion(context, "Single Stage"));
    }

    static <Decoded, Handled> Pipeline buildPipeline(final ConsumeProperties properties,
                                                     final Decoder<Decoded> decode,
                                                     final Handler<Decoded, Handled> handle,
                                                     final Interpreter<Handled, ConsumeResult> interpret) {

        return Pipeline.from(multiStageToPipeline(properties, decode, handle, interpret));
    }

    // DO NOT make this public
    static <Decoded, Handled>
    BiFutureFunction<Message, OperationContext, ConsumeResult> multiStageToPipeline(
            final ConsumeProperties properties,
            final Decoder<Decoded> decode,
            final Handler<Decoded, Handled> handle,
            final Interpreter<Handled, ConsumeResult> interpret) {

        final var tag = properties.getName();
        final Supplier<ProjectionMessageEnricher> projectionMessageEnricherSupplier =
                ProjectionMessageEnricher::getInstance;

        // For all the pipeline stages, if the calls are further chained in the future,
        // keep the `withContext` call as the last.
        final var decoder =
                decode
                        .withPropertiesHeaders(properties.getPropertiesHeaderFilter())
                        .withPropagatedHeaders(properties.getPropagatedHeaderFilter())
                        .withFilter(properties.getFilter())
                        .withMeasure(tag)
                        .withProjectionEnrichment(projectionMessageEnricherSupplier)
                        .withContext();

        final var handler =
                handle
                        .withMeasure(tag)
                        .withProjectionEnrichment(projectionMessageEnricherSupplier)
                        .withContext();

        final var interpreter =
                interpret
                        .withResult(properties.getCancellationSource())
                        .withMeasure(tag)
                        .withProjectionEnrichment(projectionMessageEnricherSupplier)
                        .withContext();

        return (Message message, OperationContext context) ->
                decoder
                        .decode(message, context)
                        .thenComposeAsync(decoded -> {
                            logStageCompletion(context, "Decode");
                            return handler.handle(decoded, context);
                        })
                        .thenComposeAsync(handled -> {
                            logStageCompletion(context, "Handle");
                            return interpreter.interpret(handled, context);
                        });
    }

    private static void logStageCompletion(final OperationContext context,
                                           final String stageName) {
        context.apply();
        log.debug("{} completed", () -> stageName);
    }
}
