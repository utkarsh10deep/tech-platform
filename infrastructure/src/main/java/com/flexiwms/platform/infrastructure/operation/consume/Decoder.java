package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;

import java.util.HashMap;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Predicate;

@FunctionalInterface
public interface Decoder<T> extends BiFutureFunction<Message, OperationContext, Optional<T>>{
    static <T> Decoder<T> from(final BiFunction<Message, OperationContext, Optional<T>> function) {
        return (message, context) -> CompletableFuture.supplyAsync(() -> {
            context.apply();
            return function.apply(message, context);
        });
    }

    default Decoder<T> withFilter(final Predicate<Message> filter) {
        return (message, context) -> CompletableFuture.supplyAsync(() -> filter.test(message))
                .thenCompose(proceed -> {
                    if(proceed) {
                        return apply(message, context);
                    } else {
                        return CompletableFuture.completedFuture(Optional.empty());
                    }
                });
    }
    default Decoder<T> withPropertiesHeader(final Predicate<String> propertiesHeaderFilter) {
        return (message, context) -> {
            if(propertiesHeaderFilter != NO_PROPERTIES_HEADER_FILTER) {
                setPropertiesHeaders(message, context, propertiesHeaderFilter);
            }
            return apply(message, context);
        };
    }
    private void setPropertiesHeaders(Message message, OperationContext context, Predicate<String> propertiesHeaderFilter) {
        var headers = new HashMap<String, Object>();
        for(var entry : message.getMetadata().entrySet()) {
            if(propertiesHeaderFilter.test(entry.getKey())) {
                headers.put(entry.getKey(), entry.getValue());
            }
        }
        context.addProperties(headers);
    }

    default Decoder<T> withPropagatedHeaders(final Predicate<String> propagatedHeaderFilter) {
        return (message, context) -> {
            if(propagatedHeaderFilter != NO_PROPAGATED_HEADER_FILTER) {
                setPropagatedHeaders(message, context, propagatedHeaderFilter);
            }
            return apply(message, context);
        };
    }
    private void setPropagatableHeaders(Message message, OperationContext context, Predicate<String> propagatedHeaderFilter) {
        var headers = new HashMap<String, Object>();
        for (var entry : message.getMetadata().entrySet()) {
            if (propagatedHeaderFilter.test(entry.getKey())) {
                headers.put(entry.getKey(), entry.getValue());
            }
        }
        context.addPropagatedProperties(headers);
    }

    default Decoder<T> withContext() {
        return (message, context) -> OperationContext.withContext(this, message, context);
    }

    default Decoder<T> withMeasure(final String tag) {
        return
                (message, context) ->
                        MeasureUtil
                                .withMeasure(this, OperationConstants.CONSUMER_GROUP, OperationConstants.DECODE_ELAPSED_TIME, tag)
                                .apply(message, context);
    }

    default Decoder<T> withProjectionEnrichment(Supplier<ProjectionMessageEnricher> projectionMessageEnricherSupplier) {
        return (message, context) -> {
            if(context.getProperty(IS_ARCHIVAL_ENABLED)) {
                return projectionMessageEnricherSupplier.get()
                        .withEnrichProjectionMessage(this, ProjectionMessageEnricher.OperationType.DECODE)
                        .apply(message, context);
            }
            return this.apply(message, context);
        };
    }

    @Override
    default CompletableFuture<Optional<T>> apply(final Message message, final OperationContext context) {
        return decode(message, context);
    }

    CompletableFuture<Optional<T>> decode(final Message message, OperationContext context);
}
