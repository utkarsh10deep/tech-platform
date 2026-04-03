package com.flexiWMS.common.unitconversion.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;

public class HandlerWriterConfig {

    @JsonProperty("name")
    private String name;

    @JsonProperty("writePropertiesBuilder")
    private WriteProperties.WritePropertiesBuilder writePropertiesBuilder;

    public String getName() {
        return name;
    }

    public WriteProperties.WritePropertiesBuilder getWritePropertiesBuilder() {
        return writePropertiesBuilder;
    }
}
