package com.flexiwms.platform.infrastructure.messaging.resources.kafka;

import com.flexiwms.platform.infrastructure.resources.Resource;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.net.URISyntaxException;

public class KafkaResource implements Resource {
    static final String SCHEME = "kafka";


    @Override
    public String getScheme() {
        return SCHEME;
    }

    @Override
    public ResourceDefinition parse(String uri) throws URISyntaxException {
        return KafkaDefinition.parse(uri);
    }
}
