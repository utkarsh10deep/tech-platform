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
interface Handler<T, R> extends BiFutureFunction<Optional<T>, OperationContext, Optional<R>> {

    static <T, R> Handler<T, R> from(
            final BiFutureFunction<T, OperationContext, Optional<R>> function) {
        return (decoded, context) ->
                decoded
                        .map(d -> function.apply(d, context))
                        .orElseGet(() -> CompletableFuture.completedFuture(Optional.empty()));
    }

    default Handler<T, R> withContext() {
        return (message, context) ->
                OperationContext.withContext(this, message, context);
    }

    default Handler<T, R> withMeasure(final String tag) {
        return (decoded, context) ->
                MeasureUtil
                        .withMeasure(
                                this,
                                OperationConstants.CONSUMER_GROUP,
                                OperationConstants.HANDLE_ELAPSED_TIME,
                                tag)
                        .apply(decoded, context);
    }

    default Handler<T, R> withProjectionEnrichment(
            Supplier<ProjectionMessageEnricher> projectionMessageEnricherSupplier) {
        return (decoded, context) -> {
            if (context.getProperty(IS_ARCHIVAL_ENABLED)) {
                projectionMessageEnricherSupplier.get()
                        .withEnrichProjectionMessage(
                                this,
                                ProjectionMessageEnricher.OperationType.HANDLE)
                        .apply(decoded, context);
            }

            return this.apply(decoded, context);
        };
    }

    @Override
    default CompletableFuture<Optional<R>> apply(
            final Optional<T> decoded,
            final OperationContext context) {
        return handle(decoded, context);
    }

    CompletableFuture<Optional<R>> handle(
            final Optional<T> decoded,
            final OperationContext context);
}
