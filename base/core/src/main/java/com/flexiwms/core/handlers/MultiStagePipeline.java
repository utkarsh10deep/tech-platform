package com.flexiwms.core.handlers;

import com.flexiwms.core.adapters.DataAdapter;
import com.flexiwms.core.utils.ResourceHelper;
import com.flexiwms.core.utils.ValidationException;
import com.flexiwms.core.utils.Validator;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.MultiStageConsumePipeline;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class MultiStagePipeline<Decoded, Handled> implements MultiStageConsumePipeline<Decoded, Handled> {

    private static final Logger log = LogManager.getLogger(MultiStagePipeline.class);
    public static final String MESSAGE_PARTITION_ID = "messagePartitionKey";
    private final String handlerName;
    private final String sink;
    private final Class<Decoded> decoded;
    private final Class<Handled> handled;
    private final DataAdapter sourceAdapter;
    private final DataAdapter sinkAdapter;
    private ResourceDefinition sinkDefinition;
    private Function<Decoded, Map<String, Optional<String>>> decodedIds;
    private Function<Handled, Map<String, Optional<String>>> handledIds;
    private RetryPolicy writeRetryPolicy;
    private WriteProperties writeProperties;
    private List<Validator<Message>> preDecodeValidators;
    private List<Validator<Decoded>> postDecodeValidators;

    /**
     * Creates the handler type and sets up the consumption pipeline details.
     * failure behavior settings and defaults to BLOCK which will be the most common processing pattern for most
     * services. Filter will be off by default
     */
    public MultiStagePipeline(
            String sink,
            Class<Decoded> decoded,
            Class<Handled> handled,
            DataAdapter sourceAdapter,
            DataAdapter sinkAdapter) {
        this.handlerName = decoded.getSimpleName();
        this.sink = sink;
        this.decoded = decoded;
        this.handled = handled;
        this.decodedIds = (Decoded m) -> Collections.emptyMap();
        this.handledIds = (Handled m) -> Collections.emptyMap();
        this.sourceAdapter = sourceAdapter;
        this.sinkAdapter = sinkAdapter;
        this.sinkDefinition = ResourceFactory.parse(this.sink);
        this.preDecodeValidators = new ArrayList<>();
        this.postDecodeValidators = new ArrayList<>();
        this.writeProperties = WriteProperties.EMPTY;
    }

    protected Decoded decodeMessage(final Message message, final OperationContext context) {
        return sourceAdapter.from(decoded, message, context);
    }

    @Override
    public Optional<Decoded> decode(final Message message, final OperationContext context) {
        try {
            log.debug("incoming message: {}", () -> new String(message.getData()));
            validatePreDecode(message);
            final var response = decodeMessage(message, context);
            message.getPartitionId().ifPresent((String partition) ->
                    context.addProperty(MESSAGE_PARTITION_ID, partition));
            decodedIds.apply(response).forEach((String k, Optional<String> v) ->
                    context.addAdditionalTrace(k, v.orElse(null)));
            context.apply();
            log.info("decoded message {}", () -> response.getClass().getSimpleName());
            onMessageDecoded(message, response, context);
            return Optional.ofNullable(response);
        } catch (Exception ex) {
            log.error("Could not decode incoming message: {}", new String(message.getData()), ex);
            throw new NonTransientException(ex);
        }
    }

    @Override
    public CompletableFuture<Optional<Handled>> handle(final Decoded decoded, final OperationContext context) {
        try {
            validatePostDecode(decoded);
            Handled internal = sinkAdapter.map(this.handled, decoded, context);
            return CompletableFuture.completedFuture(Optional.of(internal));
        } catch (Exception ex) {
            log.error("Could not handle decoded message: {}", decoded, ex);
            throw new NonTransientException(ex);
        }
    }

    @Override
    public CompletableFuture<ConsumeResult> interpret(final Handled handled, final OperationContext context) {
        return ResourceHelper.write(handled, handledIds, sinkDefinition, sinkAdapter, writeProperties, context)
                .thenApply(ignored -> ConsumeResult.EMPTY);
    }

    protected void onMessageDecoded(final Message message, final Decoded decoded, final OperationContext context) {
        // Do nothing by default
    }

    protected void validatePreDecode(final Message message) {
        final var exceptionMessages = preDecodeValidators.stream()
                .filter(p -> p.getPredicate().test(message))
                .map(x -> x.getException().get())
                .toList();
        if (exceptionMessages.size() > 0) {
            throw new ValidationException(exceptionMessages);
        }
    }

    protected void validatePostDecode(final Decoded decoded) {
        final var exceptionMessages = postDecodeValidators.stream()
                .filter(p -> p.getPredicate().test(decoded))
                .map(x -> x.getException().get())
                .toList();
        if (exceptionMessages.size() > 0) {
            throw new ValidationException(exceptionMessages);
        }
    }

    public Function<Decoded, Map<String, Optional<String>>> getDecodedIds() {
        return decodedIds;
    }

    public MultiStagePipeline<Decoded, Handled> setDecodedIds(final Function<Decoded, Map<String, Optional<String>>> decodedIds) {
        this.decodedIds = decodedIds;
        return this;
    }

    public Function<Handled, Map<String, Optional<String>>> getHandledIds() {
        return handledIds;
    }

    public MultiStagePipeline<Decoded, Handled> setHandledIds(final Function<Handled, Map<String, Optional<String>>> handledIds) {
        this.handledIds = handledIds;
        return this;
    }

    public String getHandlerName() {
        return handlerName;
    }

    public String getSink() {
        return sink;
    }

    public Class<Decoded> getDecoded() {
        return decoded;
    }

    public Class<Handled> getHandled() {
        return handled;
    }

    public DataAdapter getSourceAdapter() {
        return sourceAdapter;
    }

    public DataAdapter getSinkAdapter() {
        return sinkAdapter;
    }

    public ResourceDefinition getSinkDefinition() {
        return sinkDefinition;
    }

    public MultiStagePipeline<Decoded, Handled> setSinkDefinition(ResourceDefinition sinkDefinition) {
        this.sinkDefinition = sinkDefinition;
        return this;
    }

    public RetryPolicy getWriteRetryPolicy() {
        return writeRetryPolicy;
    }

    public MultiStagePipeline<Decoded, Handled> setWriteRetryPolicy(RetryPolicy writeRetryPolicy) {
        this.writeRetryPolicy = writeRetryPolicy;
        return this;
    }

    public WriteProperties getWriteProperties() {
        return writeProperties;
    }

    public MultiStagePipeline<Decoded, Handled> setWriteProperties(WriteProperties writeProperties) {
        this.writeProperties = writeProperties;
        return this;
    }

    public List<Validator<Message>> getPreDecodeValidators() {
        return preDecodeValidators;
    }

    public List<Validator<Decoded>> getPostDecodeValidators() {
        return postDecodeValidators;
    }

    public MultiStagePipeline<Decoded, Handled> setPreDecodeValidators(List<Validator<Message>> preDecodeValidators) {
        this.preDecodeValidators = preDecodeValidators;
        return this;
    }

    public MultiStagePipeline<Decoded, Handled> setPostDecodeValidators(List<Validator<Decoded>> postDecodeValidators) {
        this.postDecodeValidators = postDecodeValidators;
        return this;
    }
}
