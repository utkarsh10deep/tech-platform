package com.flexiwms.core.handlers;

import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;
import com.flexiwms.platform.infrastructure.operation.consume.Consumer;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;

public class SingleStageHandler extends SingleStagePipeline {

    private final String source;

    /**
     * Creates the handler type and sets up the consumption pipeline details.
     * failure behavior settings and defaults to BLOCK which will be the most common processing pattern for most
     * services. Filter will be off by default
     */
    public SingleStageHandler(
            String source,
            String sink,
            String handlerName) {
        super(sink, handlerName);
        this.source = source;
    }

    public void run(ConsumeProperties consumeProperties, WriteProperties writeProperties) {
        ResourceDefinition sourceDefinition = ResourceFactory.parse(this.source);
        setWriteRetryPolicy(writeProperties.getRetryPolicy());
        setWriteProperties(writeProperties);

        Consumer.consume(consumeProperties,
                sourceDefinition,
                this::stage);
    }

    public String getSource() {
        return source;
    }
}
