package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.operation.OperationConstants;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.utils.MeasureUtil;
import com.flexiwms.platform.infrastructure.utils.ProjectionMessageEnricher;

import static com.flexiwms.platform.infrastructure.operation.OperationContext.IS_ARCHIVAL_ENABLED;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@FunctionalInterface
interface Pipeline extends BiFutureFunction<Message, OperationContext, ConsumeResult> {

    static Pipeline noOp() {
        return (message, context) ->
                CompletableFuture.completedFuture(ConsumeResult.EMPTY);
    }

    /** Alias for {@link #noOp()} (conditional consumer branch that skips processing). */
    static Pipeline noop() {
        return noOp();
    }

    static Pipeline from(
            final BiFutureFunction<Message, OperationContext, ConsumeResult> function) {
        return function::apply;
    }

    default Pipeline withMeasure(final String tag) {
        return (decoded, context) ->
                MeasureUtil
                        .withMeasure(
                                this,
                                OperationConstants.CONSUMER_GROUP,
                                OperationConstants.TOTAL_ELAPSED_TIME,
                                tag)
                        .apply(decoded, context);
    }

    default Pipeline withFailureBehavior(
            final FailureBehavior failureBehavior,
            final String consumerName,
            final String identifier) {
        return withFailureBehavior(
                failureBehavior,
                consumerName,
                identifier,
                ConsumeFailure.NO_REPLAY_DESTINATION_INDICATOR);
    }

    default Pipeline withFailureBehavior(
            final FailureBehavior failureBehavior,
            final String consumerName,
            final String identifier,
            final String replayDestination) {

        return (Message message, OperationContext context) ->
                this.apply(message, context)
                        .handleAsync((result, ex) -> {
                            if (ex != null) {
                                return failureBehavior.apply(
                                        consumerName,
                                        identifier,
                                        replayDestination,
                                        ex,
                                        message,
                                        context,
                                        this);
                            }
                            return CompletableFuture.completedFuture(result);
                        })
                        .thenComposeAsync(result -> result);
    }

    default Pipeline withBookmarkProjectionMessage(
            final String projectionSink,
            final Supplier<ProjectionMessageEnricher> projectionMessageEnricher) {

        return (Message message, OperationContext context) -> {
            if (context.getProperty(IS_ARCHIVAL_ENABLED)) {
                context.addProperty("projectionSink", projectionSink);

                return projectionMessageEnricher.get()
                        .withEnrichProjectionMessage(
                                this,
                                ProjectionMessageEnricher.OperationType.BOOKMARK)
                        .apply(message, context);
            } else {
                return this.apply(message, context);
            }
        };
    }

    @Override
    default CompletableFuture<ConsumeResult> apply(
            final Message message,
            final OperationContext context) {
        return execute(message, context);
    }

    CompletableFuture<ConsumeResult> execute(
            final Message message,
            final OperationContext context);
}
