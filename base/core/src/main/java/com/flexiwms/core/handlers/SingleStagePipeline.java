package com.flexiwms.core.handlers;

import com.flexiwms.core.utils.ResourceHelper;
import com.flexiwms.core.utils.ValidationException;
import com.flexiwms.core.utils.Validator;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.consume.SingleStageConsumePipeline;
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

public class SingleStagePipeline implements SingleStageConsumePipeline {

    private static final Logger log = LogManager.getLogger(SingleStagePipeline.class);

    private final String sink;
    private final String handlerName;
    private RetryPolicy writeRetryPolicy;
    private WriteProperties writeProperties;
    private ResourceDefinition sinkDefinition;
    private Function<Message, Map<String, Optional<String>>> stageIds;
    private List<Validator<Message>> validators;

    /**
     * Creates the handler type and sets up the consumption pipeline details.
     * failure behavior settings and defaults to BLOCK which will be the most common processing pattern for most
     * services. Filter will be off by default
     */
    public SingleStagePipeline(
            String sink,
            String handlerName) {
        this.sink = sink;
        this.sinkDefinition = ResourceFactory.parse(sink);
        this.handlerName = handlerName;
        this.stageIds = (Message m) -> Collections.emptyMap();
        this.validators = new ArrayList<>();
        this.writeProperties = WriteProperties.EMPTY;
    }

    @Override
    public CompletableFuture<Void> stage(Message message, OperationContext context) {
        try {
            validatePreStage(message);
            stageIds.apply(message).forEach((String k, Optional<String> v) ->
                    context.addAdditionalTrace(k, v.orElse(null)));
            final var messageToWrite = ResourceHelper.cloneMessage(message);
            return ResourceHelper.write(messageToWrite, sinkDefinition, writeProperties, context);
        } catch (Exception ex) {
            log.error("Could not process message: {}", new String(message.getData()), ex);
            throw new NonTransientException(ex);
        }
    }

    protected void validatePreStage(final Message message) {
        final var exceptionMessages = validators.stream()
                .filter(p -> p.getPredicate().test(message))
                .map(x -> x.getException().get())
                .toList();

        if (exceptionMessages.size() != 0) {
            throw new ValidationException(exceptionMessages);
        }
    }

    public String getHandlerName() {
        return handlerName;
    }

    public String getSink() {
        return sink;
    }

    public ResourceDefinition getSinkDefinition() {
        return sinkDefinition;
    }

    public SingleStagePipeline setSinkDefinition(ResourceDefinition sinkDefinition) {
        this.sinkDefinition = sinkDefinition;
        return this;
    }

    public RetryPolicy getWriteRetryPolicy() {
        return writeRetryPolicy;
    }

    public void setWriteRetryPolicy(RetryPolicy writeRetryPolicy) {
        this.writeRetryPolicy = writeRetryPolicy;
    }

    public WriteProperties getWriteProperties() {
        return writeProperties;
    }

    public void setWriteProperties(WriteProperties writeProperties) {
        this.writeProperties = writeProperties;
    }

    public Function<Message, Map<String, Optional<String>>> getStageIds() {
        return stageIds;
    }

    public void setStageIds(Function<Message, Map<String, Optional<String>>> stageIds) {
        this.stageIds = stageIds;
    }

    public List<Validator<Message>> getValidators() {
        return validators;
    }

    public void setValidators(List<Validator<Message>> validators) {
        this.validators = validators;
    }
}
