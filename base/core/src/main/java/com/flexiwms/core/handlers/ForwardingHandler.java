package com.flexiwms.core.handlers;

import com.flexiwms.core.utils.ResourceHelper;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;
import com.flexiwms.platform.infrastructure.operation.consume.Consumer;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.operation.write.Writer;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URISyntaxException;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * This handler should be used when we simply need to forward what we receive as-is without deserializing
 */
public class ForwardingHandler {

    private static final Logger log = LogManager.getLogger(ForwardingHandler.class);
    private final String handlerName;
    private final String source;
    private final String sink;
    private RetryPolicy writeRetryPolicy;
    private WriteProperties writeProperties;
    private ResourceDefinition sinkDefinition;

    /**
     * Creates the handler type and sets up the consumption pipeline details,
     * failure behavior settings and defaults to BLOCK which will be the most common processing pattern for most
     * services. Filter will be off by default
     */
    public ForwardingHandler(String handlerName, String source, String sink) {
        this.handlerName = handlerName;
        this.source = source;
        this.sink = sink;
    }

    public Optional<Message> decode(final Message message, final OperationContext context) {
        log.debug("incoming message: {}", () -> new String(message.getData()));
        return Optional.of(message);
    }

    public CompletableFuture<Optional<Message>> handle(final Message message, final OperationContext context) {
        return CompletableFuture.completedFuture(Optional.of(message));
    }

    public CompletableFuture<ConsumeResult> interpret(final Message message, final OperationContext context) {
        context.apply();
        var cloneCopyOfMessage = ResourceHelper.cloneMessage(message);
        return Writer.write(context, writeProperties, sinkDefinition, cloneCopyOfMessage)
                .thenAccept(ResourceHelper.EMPTY_CONSUMER)
                .whenComplete((Void result, Throwable ex) -> ResourceHelper.whenComplete(context, sinkDefinition, cloneCopyOfMessage, ex, log))
                .thenApply(ignored -> ConsumeResult.EMPTY);
    }

    public void run(ConsumeProperties consumeProperties, RetryPolicy retryPolicy) throws URISyntaxException {
        ResourceDefinition sourceDefinition = ResourceFactory.parse(this.source);
        this.writeRetryPolicy = retryPolicy;
        this.sinkDefinition = ResourceFactory.parse(this.sink);
        this.writeProperties =
                new WriteProperties
                        .WritePropertiesBuilder()
                        .withName(handlerName)
                        .withRetryPolicy(writeRetryPolicy)
                        .build();

        Consumer.consume(consumeProperties,
                sourceDefinition,
                this::decode,
                this::handle,
                this::interpret);
    }

    public String getHandlerName() {
        return handlerName;
    }

    public String getSource() {
        return source;
    }

    public String getSink() {
        return sink;
    }

    public ResourceDefinition getSinkDefinition() {
        return sinkDefinition;
    }

    public ForwardingHandler setSinkDefinition(ResourceDefinition sinkDefinition) {
        this.sinkDefinition = sinkDefinition;
        return this;
    }

    public RetryPolicy getWriteRetryPolicy() {
        return writeRetryPolicy;
    }

    public WriteProperties getWriteProperties() {
        return writeProperties;
    }
}
