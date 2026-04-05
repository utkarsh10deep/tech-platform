package com.flexiwms.core.handlers;


import com.flexiwms.platform.infrastructure.operation.consume.ConditionalConsumer;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;
import com.flexiwms.platform.infrastructure.operation.consume.Consumer;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;

import java.util.List;

public class MultiplePipelineHandler {

    private final String source;
    private final List<ConditionalConsumer> conditionalConsumerList;

    public MultiplePipelineHandler(
            String source,
            List<ConditionalConsumer> conditionalConsumerList
    ) {
        this.conditionalConsumerList = conditionalConsumerList;
        this.source = source;
    }

    public void run(ConsumeProperties consumeProperties) {
        ResourceDefinition sourceDefinition = ResourceFactory.parse(this.source);
        Consumer.consume(consumeProperties, sourceDefinition, conditionalConsumerList);
    }

    public String getSource() {
        return source;
    }

    public List<ConditionalConsumer> getConditionalConsumerList() {
        return conditionalConsumerList;
    }
}
