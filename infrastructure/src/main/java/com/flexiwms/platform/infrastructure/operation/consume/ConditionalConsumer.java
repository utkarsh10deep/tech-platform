package com.flexiwms.platform.infrastructure.operation.consume;

public interface ConditionalConsumer {
    ConsumePipeline getConsumePipeline();
    Predicate<Message> getPredicate();
}
