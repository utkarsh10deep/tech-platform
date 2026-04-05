package com.flexiwms.core.utils;

import com.flexiwms.core.adapters.DataAdapter;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.operation.write.Writer;
import com.flexiwms.platform.infrastructure.persistence.operation.query.Queries;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryProperties;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class ResourceHelper {

    public static final java.util.function.Consumer<WriteResult> EMPTY_CONSUMER = x -> {
    };

    public static final java.util.function.Consumer<QueryResult> EMPTY_QUERY_CONSUMER = x -> {
    };

    private static Logger log = LogManager.getLogger(ResourceHelper.class);

    private ResourceHelper() {
        throw new IllegalStateException("Utility class");
    }

    public static CompletableFuture<Void> write(final Message message,
                                                final ResourceDefinition sinkDefinition,
                                                final WriteProperties writeProperties,
                                                final OperationContext context) {
        return write(message, sinkDefinition, writeProperties, Collections.emptyMap(), context);
    }

    public static CompletableFuture<Void> write(final Message message,
                                                final ResourceDefinition sinkDefinition,
                                                final WriteProperties writeProperties,
                                                final Map<String, Object> additionalMetadata,
                                                final OperationContext context) {
        message.addMetadata(additionalMetadata);
        return Writer.write(context, writeProperties, sinkDefinition, message)
                .thenAccept(EMPTY_CONSUMER)
                .whenComplete((Void result, Throwable ex) -> whenComplete(context, sinkDefinition, message, ex, log));
    }

    public static <Handled> CompletableFuture<Void> write(final Handled handled,
                                                          final Function<Handled, Map<String, Optional<String>>> getHandledIds,
                                                          final ResourceDefinition sinkDefinition,
                                                          final DataAdapter sinkAdapter,
                                                          final WriteProperties writeProperties,
                                                          final Map<String, Object> additionalMetadata,
                                                          final OperationContext context) {
        getHandledIds.apply(handled).forEach((String k, Optional<String> v) -> context.addAdditionalTrace(k, v.orElse(null)));
        context.apply();
        log.info("handled message {}", () -> handled.getClass().getSimpleName());
        Message message = sinkAdapter.to(handled, context);
        message.addMetadata(additionalMetadata);

        return Writer.write(context, writeProperties, sinkDefinition, message)
                .thenAccept(EMPTY_CONSUMER)
                .whenComplete((Void result, Throwable ex) -> whenComplete(context, sinkDefinition, message, ex, log));
    }

    public static <Handled> CompletableFuture<Void> write(final Handled handled,
                                                          final Function<Handled, Map<String, Optional<String>>> getHandledIds,
                                                          final ResourceDefinition sinkDefinition,
                                                          final DataAdapter sinkAdapter,
                                                          final WriteProperties writeProperties,
                                                          final OperationContext context) {
        return write(handled, getHandledIds, sinkDefinition, sinkAdapter, writeProperties, Collections.emptyMap(), context);
    }

    public static <Handled> CompletableFuture<WriteManyResult> writeMany(final List<Handled> handled,
                                                                         final Function<Handled, Map<String, Optional<String>>> getHandledIds,
                                                                         final ResourceDefinition sinkDefinition,
                                                                         final DataAdapter sinkAdapter,
                                                                         final WriteProperties writeProperties,
                                                                         final Map<String, Object> additionalMetadata,
                                                                         final OperationContext context) {
        if (!handled.isEmpty()) {
            List<Message> messages = new ArrayList<>();
            //using the first message to get the ids for the context
            getHandledIds.apply(handled.get(0)).forEach((String k, Optional<String> v) -> context.addAdditionalTrace(k, v.orElse(null)));
            context.apply();
            handled.forEach((Handled h) -> {
                log.info("Handled message {}", () -> h.getClass().getSimpleName()); //NOSONAR
                Message message = sinkAdapter.to(h, context);
                message.addMetadata(additionalMetadata);
                messages.add(message);
            });

            return Writer.writeMany(context, writeProperties, sinkDefinition, messages)
                    .whenComplete((WriteManyResult result, Throwable ex) -> whenComplete(context, sinkDefinition, messages, ex, log));
        } else {
            throw new IllegalArgumentException("handled list is empty");
        }
    }

    public static <Handled> CompletableFuture<WriteManyResult> writeMany(final List<Handled> handled,
                                                                         final Function<Handled, Map<String, Optional<String>>> getHandledIds,
                                                                         final ResourceDefinition sinkDefinition,
                                                                         final DataAdapter sinkAdapter,
                                                                         final WriteProperties writeProperties,
                                                                         final OperationContext context) {
        return writeMany(handled, getHandledIds, sinkDefinition, sinkAdapter, writeProperties, Collections.emptyMap(), context);
    }

    public static <Handled> CompletableFuture<Void> execute(final Handled handled,
                                                            final Function<Handled, Map<String, Optional<String>>> getHandledIds,
                                                            final ResourceDefinition sinkDefinition,
                                                            final DataAdapter sinkAdapter,
                                                            final QueryProperties queryProperties,
                                                            final String query,
                                                            final OperationContext context) {
        return execute(handled, getHandledIds, sinkDefinition, sinkAdapter, queryProperties, query, Collections.emptyMap(), context);
    }

    public static <Handled> CompletableFuture<Void> execute(final Handled handled, // TODO : Refactor to have maximum 7 parameters - JIRA :
                                                            final Function<Handled, Map<String, Optional<String>>> getHandledIds,
                                                            final ResourceDefinition sinkDefinition,
                                                            final DataAdapter sinkAdapter,
                                                            final QueryProperties queryProperties,
                                                            final String query,
                                                            final Map<String, Object> additionalMetadata,
                                                            final OperationContext context) {
        getHandledIds.apply(handled).forEach((String k, Optional<String> v) -> context.addAdditionalTrace(k, v.orElse(null)));
        context.apply();
        log.info("Handled message {}", () -> handled.getClass().getSimpleName());
        Message message = sinkAdapter.to(handled, context);
        message.addMetadata(additionalMetadata);

        return Queries.execute(context, queryProperties, sinkDefinition, query, new HashMap<>())
                .thenAccept(EMPTY_QUERY_CONSUMER)
                .whenComplete((Void result, Throwable ex) -> whenComplete(context, sinkDefinition, message, ex, log));
    }

    public static <Handled> CompletableFuture<Void> executeWithParams(final Handled handled,
                                                                      final Function<Handled, Map<String, Optional<String>>> getHandledIds,
                                                                      final ResourceDefinition sinkDefinition,
                                                                      final DataAdapter sinkAdapter,
                                                                      final QueryProperties queryProperties,
                                                                      final String query,
                                                                      final OperationContext context) {
        return executeWithParams(handled, getHandledIds, sinkDefinition, sinkAdapter, queryProperties, query, Collections.emptyMap(), context);
    }

    public static <Handled> CompletableFuture<Void> executeWithParams(final Handled handled, // TODO : Refactor to have maximum 7 parameters - JIRA :
                                                                      final Function<Handled, Map<String, Optional<String>>> getHandledIds,
                                                                      final ResourceDefinition sinkDefinition,
                                                                      final DataAdapter sinkAdapter,
                                                                      final QueryProperties queryProperties,
                                                                      final String query,
                                                                      final Map<String, Object> additionalMetadata,
                                                                      final OperationContext context) {
        getHandledIds.apply(handled).forEach((String k, Optional<String> v) -> context.addAdditionalTrace(k, v.orElse(null)));
        context.apply();
        log.info("Handled message {}", () -> handled.getClass().getSimpleName());
        Message message = sinkAdapter.to(handled, context);
        message.addMetadata(additionalMetadata);

        return Queries.execute(context, queryProperties, sinkDefinition, query, handled, new HashMap<>())
                .thenAccept(EMPTY_QUERY_CONSUMER)
                .whenComplete((Void result, Throwable ex) -> whenComplete(context, sinkDefinition, message, ex, log));
    }

    public static void whenComplete(OperationContext context, ResourceDefinition sink, List<Message> messages, Throwable ex, Logger log) {
        context.apply();
        if (ex == null) {
            log.debug("Successfully wrote to {}", sink::getIdentifier);
        } else {
            log.error("Error writing to {}", sink.getIdentifier(), ex);
        }
        messages.forEach((Message message) -> message.dispose());
    }

    public static void whenComplete(OperationContext context, ResourceDefinition sink, Message message, Throwable ex, Logger log) {
        context.apply();
        if (ex == null) {
            log.debug("Successfully wrote to {}", sink::getIdentifier);
        } else {
            log.error("Error writing to {}", sink.getIdentifier(), ex);
        }
        message.dispose();
    }

    public static Message cloneMessage(Message originalMessage) {
        var newMessage = MessagePool
                .getInstance()
                .get()
                .setData(originalMessage.getData())
                .setId(originalMessage.getId())
                .setName(originalMessage.getName())
                .setTimestamp(originalMessage.getTimestamp())
                .setResourceProperties(originalMessage.getResourceProperties());
        originalMessage.getVersion().map(newMessage::setVersion);
        originalMessage.getPartitionId().map(newMessage::setPartitionId);
        return newMessage;
    }
}
