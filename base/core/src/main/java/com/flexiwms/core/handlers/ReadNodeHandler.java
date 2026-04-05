package com.flexiwms.core.handlers;

import com.flexiwms.core.adapters.DataAdapter;
import com.flexiwms.core.utils.ResourceHelper;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryProperties;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.SQLDefinition;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium.OperationType;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class ReadNodeHandler<Decoded> extends Handler<Decoded, Decoded> {

    static Logger log = LogManager.getLogger(ReadNodeHandler.class);
    private static final String OPERATION = "operation";
    private final ResourceDefinition sinkDefinitionToCreate;
    private final ResourceDefinition sinkDefinitionToUpdate;
    private final SQLDefinition sinkDefinitionToDelete;
    private QueryProperties queryProperties;
    private final String updateQuery;

    public ReadNodeHandler(String source,
                           String sink,
                           Class<Decoded> decoded,
                           DataAdapter sourceAdapter,
                           String updateQuery) {
        super(source, sink, decoded, decoded, sourceAdapter, sourceAdapter);
        this.updateQuery = updateQuery;
        var sinkDefinition = getSinkDefinition();
        this.sinkDefinitionToCreate =
                ResourceFactory.parse(sinkDefinition.getUri() + "&queryType=insert");
        this.sinkDefinitionToUpdate =
                ResourceFactory.parse(sinkDefinition.getUri() + "&queryType=query");
        this.sinkDefinitionToDelete =
                (SQLDefinition) ResourceFactory.parse(sinkDefinition.getUri() + "&queryType=query");
    }

    @Override
    public Optional<Decoded> decode(final Message message, final OperationContext context) {
        try {
            log.debug("incoming message: {}", () -> new String(message.getData()));
            validatePreDecode(message);
            final var response = decodeMessage(message, context);
            message.getPartitionId().ifPresent((String partition) ->
                    context.addProperty(MESSAGE_PARTITION_ID, partition));
            super.getDecodedIds().apply(response).forEach((String k, Optional<String> v) ->
                    context.addAdditionalTrace(k, v.orElse(null)));
            context.apply();
            log.info("decoded message {}", () -> response.getClass().getSimpleName());
            onMessageDecoded(message, response, context);
            // Add the cdc event to the context to be passed on to interpret.
            // We need this to understand the type of operation, and get data to perform similar operation over sink
            context.addProperty(OPERATION, message.getMetadata().get(OPERATION));
            return Optional.ofNullable(response);
        } catch (Exception ex) {
            log.error("Could not decode incoming message: {}", new String(message.getData()), ex);
            throw new NonTransientException(ex);
        }
    }

    @Override
    public CompletableFuture<Optional<Decoded>> handle(final Decoded decoded, final OperationContext context) {
        validatePostDecode(decoded);
        return CompletableFuture.completedFuture(Optional.of(decoded));
    }

    // TODO: Generalise the interpret to handle generic sinks other than SQL too
    @Override
    public CompletableFuture<ConsumeResult> interpret(final Decoded handled, final OperationContext context) {
        final var operation = (OperationType) context.getProperty(OPERATION);
        final var id = (String) context.getProperty(OperationContext.CONSUMED_MESSAGE_ID);
        return switch (operation) {
            case C -> interpretCreateEvent(handled, context);
            case U -> interpretUpdateEvent(handled, context);
            case D -> interpretDeleteEvent(handled, id, context);
            default -> {
                log.info("received unsupported event type, skipping the event {}", handled::toString);
                yield CompletableFuture.completedFuture(ConsumeResult.EMPTY);
            }
        };
    }

    public void run(ConsumeProperties consumeProperties,
                    WriteProperties writeProperties,
                    QueryProperties queryProperties) {
        this.queryProperties = queryProperties;
        super.run(consumeProperties, writeProperties);
    }

    private CompletableFuture<ConsumeResult> interpretCreateEvent(Decoded handled, OperationContext context) {
        return ResourceHelper.write(
                handled,
                getHandledIds(),
                sinkDefinitionToCreate,
                getSinkAdapter(),
                getWriteProperties(),
                context
        ).thenApply(ignored -> ConsumeResult.EMPTY);
    }

    private CompletableFuture<ConsumeResult> interpretUpdateEvent(Decoded handled, OperationContext context) {
        return ResourceHelper.executeWithParams(
                handled,
                getHandledIds(),
                sinkDefinitionToUpdate,
                getSinkAdapter(),
                queryProperties,
                updateQuery,
                context
        ).thenApply(ignored -> ConsumeResult.EMPTY);
    }

    private CompletableFuture<ConsumeResult> interpretDeleteEvent(Decoded handled,
                                                                  String id,
                                                                  OperationContext context) {
        final var deleteQuery = String.format(
                "delete from %s where %s='%s'",
                sinkDefinitionToDelete.getTableName(),
                sinkDefinitionToDelete.getPrimaryKey(),
                id
        );

        return ResourceHelper.execute(
                handled,
                getHandledIds(),
                sinkDefinitionToDelete,
                getSinkAdapter(),
                queryProperties,
                deleteQuery,
                context
        ).thenApply(ignored -> ConsumeResult.EMPTY);
    }
}
