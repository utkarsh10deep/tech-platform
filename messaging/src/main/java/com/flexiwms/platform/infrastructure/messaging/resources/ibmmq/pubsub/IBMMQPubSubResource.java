package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.pubsub;

import com.flexiwms.platform.infrastructure.resources.Resource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URISyntaxException;

public final class IBMMQPubSubResource implements Resource {

    public static final String IBMMQ_PUB_SUB_SCHEME = "ibmmq-ps";

    @Override
    public String getScheme() {
        return IBMMQ_PUB_SUB_SCHEME;
    }

    @Override
    public IBMMQPubSubDefinition parse(final String uri) throws URISyntaxException {
        return IBMMQPubSubDefinition.parse(uri);
    }
}
