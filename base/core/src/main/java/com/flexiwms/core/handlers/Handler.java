package com.flexiwms.core.handlers;

import com.flexiwms.core.adapters.DataAdapter;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;
import com.flexiwms.platform.infrastructure.operation.consume.Consumer;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;

public class Handler<Decoded, Handled> extends MultiStagePipeline<Decoded, Handled> {

    public static final String MESSAGE_PARTITION_ID = "messagePartitionKey";
    private final String source;

    /**
     * Creates the handler type and sets up the consumption pipeline details.
     * failure behavior settings and defaults to BLOCK which will be the most common processing pattern for most
     * services. Filter will be off by default
     */
    public Handler(
            String source,
            String sink,
            Class<Decoded> decoded,
            Class<Handled> handled,
            DataAdapter sourceAdapter,
            DataAdapter sinkAdapter) {
        super(sink, decoded, handled, sourceAdapter, sinkAdapter);
        this.source = source;
    }

    /**
     * @deprecated (please use the other method provided.)
     */
    @Deprecated
    public void run(ConsumeProperties consumeProperties, RetryPolicy retryPolicy) {
        ResourceDefinition sourceDefinition = ResourceFactory.parse(this.source);
        setWriteRetryPolicy(retryPolicy);
        setWriteProperties(
                new WriteProperties
                        .WritePropertiesBuilder()
                        .withName(getHandlerName())
                        .withRetryPolicy(getWriteRetryPolicy())
                        .build()
        );

        Consumer.consume(consumeProperties,
                sourceDefinition,
                this::decode,
                this::handle,
                this::interpret);
    }

    public void run(ConsumeProperties consumeProperties, WriteProperties writeProperties) {
        ResourceDefinition sourceDefinition = ResourceFactory.parse(this.source);
        setWriteRetryPolicy(writeProperties.getRetryPolicy());
        setWriteProperties(writeProperties);

        Consumer.consume(consumeProperties,
                sourceDefinition,
                this::decode,
                this::handle,
                this::interpret);
    }

    public String getSource() {
        return source;
    }
}
