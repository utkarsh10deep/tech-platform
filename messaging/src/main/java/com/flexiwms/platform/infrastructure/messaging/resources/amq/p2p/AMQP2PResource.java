package com.flexiwms.platform.infrastructure.messaging.resources.amq.p2p;


import com.flexiwms.platform.infrastructure.resources.Resource;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.net.URISyntaxException;

public class AMQP2PResource implements Resource {

    public static final String AMQ_P2P_SCHEME = "amq-p2p";
    public static final String URI_FORMAT = "amq-p2p://host/queue";

    @Override
    public String getScheme() {
        return AMQ_P2P_SCHEME;
    }

    @Override
    public ResourceDefinition parse(String uri) throws URISyntaxException {
        return AMQP2PDefinition.parse(uri);
    }
}
