package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.operation.OperationConstants;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.utils.MeasureUtil;
import com.flexiwms.platform.infrastructure.utils.ProjectionMessageEnricher;

import static com.flexiwms.platform.infrastructure.operation.OperationContext.IS_ARCHIVAL_ENABLED;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

// OptionalUsedAsFieldOrParameterType
@FunctionalInterface
interface Interpreter<T, R> extends BiFutureFunction<Optional<T>, OperationContext, R> {

    static <T, R> Interpreter<T, R> from(final BiFutureFunction<T, OperationContext, R> function) {
        return (handled, context) ->
                handled
                        .map(d -> function.apply(d, context))
                        .orElseGet(() -> CompletableFuture.completedFuture(null));
    }

    default Interpreter<T, R> withContext() {
        return (message, context) ->
                OperationContext.withContext(this, message, context);
    }

    default Interpreter<T, R> withMeasure(final String tag) {
        return (message, context) ->
                MeasureUtil
                        .withMeasure(
                                this,
                                OperationConstants.CONSUMER_GROUP,
                                OperationConstants.INTERPRET_ELAPSED_TIME,
                                tag)
                        .apply(message, context);
    }

    default Interpreter<T, R> withProjectionEnrichment(
            Supplier<ProjectionMessageEnricher> projectionMessageEnricherSupplier) {
        return (handled, context) -> {
            if (context.getProperty(IS_ARCHIVAL_ENABLED)) {
                return projectionMessageEnricherSupplier.get()
                        .withEnrichProjectionMessage(
                                this,
                                ProjectionMessageEnricher.OperationType.INTERPRET)
                        .apply(handled, context);
            } else {
                return this.apply(handled, context);
            }
        };
    }

    default Interpreter<T, ConsumeResult> withResult(final Supplier<Boolean> cancellationSource) {
        return (handled, context) ->
                this.apply(handled, context)
                        .thenApply(__ -> {
                            final var isCancelled = cancellationSource.get();
                            return new ConsumeResult().setCancelled(isCancelled);
                        });
    }

    @Override
    default CompletableFuture<R> apply(final Optional<T> t, final OperationContext context) {
        return interpret(t, context);
    }

    CompletableFuture<R> interpret(final Optional<T> handled, final OperationContext context);
}
