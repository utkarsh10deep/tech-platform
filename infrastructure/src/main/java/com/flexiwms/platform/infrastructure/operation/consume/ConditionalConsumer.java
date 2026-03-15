package com.flexiwms.platform.infrastructure.operation.consume;

import com.flexiwms.platform.infrastructure.data.Message;

import java.util.function.Predicate;

public interface ConditionalConsumer {
    ConsumePipeline getConsumePipeline();
    Predicate<Message> getPredicate();
}
