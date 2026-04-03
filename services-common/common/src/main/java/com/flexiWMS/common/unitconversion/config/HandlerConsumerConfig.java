package com.flexiWMS.common.unitconversion.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;

public class HandlerConsumerConfig {

    @JsonProperty("name")
    private String name;

    @JsonProperty("consumePropertiesBuilder")
    private ConsumeProperties.ConsumePropertiesBuilder consumePropertiesBuilder;

    public String getName() {
        return name;
    }

    public ConsumeProperties.ConsumePropertiesBuilder getConsumePropertiesBuilder() {
        return consumePropertiesBuilder;
    }
}
