package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.utils.ProjectionMessageEnricher;

import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.flexiwms.platform.infrastructure.operation.OperationContext.IS_ARCHIVAL_ENABLED;
import static com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties.NO_PROPAGATION_HEADER_FILTER;
import static com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties.NO_PROPERTIES_HEADER_FILTER;

@FunctionalInterface
interface SingleStage<T> extends BiFutureFunction<Message, OperationContext, T> {

    static <T> SingleStage<T> from(final BiFutureFunction<Message, OperationContext, T> function) {
        return function::apply;
    }

    default SingleStage<T> withFilter(final Predicate<Message> filter) {
        return (message, context) ->
                CompletableFuture
                        .supplyAsync(() -> filter.test(message))
                        .thenCompose(proceed -> {
                            if (proceed) {
                                return apply(message, context);
                            } else {
                                return CompletableFuture.completedFuture(null);
                            }
                        });
    }

    default SingleStage<T> withPropertiesHeaders(final Predicate<String> propertiesHeaderFilter) {
        return (message, context) -> {
            if (propertiesHeaderFilter != NO_PROPERTIES_HEADER_FILTER) {
                setPropertiesHeaders(message, context, propertiesHeaderFilter);
            }

            return apply(message, context);
        };
    }

    private void setPropertiesHeaders(
            Message message,
            OperationContext context,
            Predicate<String> propertiesHeaderFilter) {

        // Do not refactor this loop with streams and collectors. The Collectors.toMap() will result in
        // a null-pointer exception if the header value is null. That is a valid value for headers, and
        // propagation should be permitted.
        var headers = new HashMap<String, Object>();
        for (var entry : message.getMetadata().entrySet()) {
            if (propertiesHeaderFilter.test(entry.getKey())) {
                headers.put(entry.getKey(), entry.getValue());
            }
        }

        context.addProperties(headers);
    }

    default SingleStage<T> withPropagatedHeaders(final Predicate<String> propagateHeaderFilter) {
        return (message, context) -> {
            if (propagateHeaderFilter != NO_PROPAGATION_HEADER_FILTER) {
                setPropagatableHeaders(message, context, propagateHeaderFilter);
            }

            return apply(message, context);
        };
    }

    private void setPropagatableHeaders(
            Message message,
            OperationContext context,
            Predicate<String> propagateHeaderFilter) {

        // Do not refactor this loop with streams and collectors. The Collectors.toMap() will result in
        // a null-pointer exception if the header value is null. That is a valid value for headers, and
        // propagation should be permitted.
        var headers = new HashMap<String, Object>();
        for (var entry : message.getMetadata().entrySet()) {
            if (propagateHeaderFilter.test(entry.getKey())) {
                headers.put(entry.getKey(), entry.getValue());
            }
        }

        context.addPropagatedProperties(headers);
    }

    default SingleStage<ConsumeResult> withResult(final Supplier<Boolean> cancellationSource) {
        return (handled, context) ->
                this
                        .apply(handled, context)
                        .thenApply(__ -> {
                            final var isCancelled = cancellationSource.get();
                            return new ConsumeResult().setCancelled(isCancelled);
                        });
    }

    default SingleStage<T> withProjectionEnrichment() {
        return (handled, context) -> {
            if (context.getProperty(IS_ARCHIVAL_ENABLED)) {
                return ProjectionMessageEnricher.getInstance()
                        .withEnrichProjectionMessage(
                                this,
                                ProjectionMessageEnricher.OperationType.SINGLE_STAGE)
                        .apply(handled, context);
            } else {
                return this.apply(handled, context);
            }
        };
    }

    default SingleStage<T> withContext() {
        return (message, context) ->
                OperationContext.withContext(this, message, context);
    }
}