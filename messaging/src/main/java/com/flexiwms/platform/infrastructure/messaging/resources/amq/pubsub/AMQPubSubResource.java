package com.flexiwms.platform.infrastructure.messaging.resources.amq.pubsub;

import com.flexiwms.platform.infrastructure.resources.Resource;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.net.URISyntaxException;

public class AMQPubSubResource implements Resource {

    public static final String AMQ_PUB_SUB_SCHEME = "amq-ps";
    public static final String URI_FORMAT = "amq-ps://host/topic";

    @Override
    public String getScheme() {
        return AMQ_PUB_SUB_SCHEME;
    }

    @Override
    public ResourceDefinition parse(String uri) throws URISyntaxException {
        return AMQPubSubDefinition.parse(uri);
    }
}
