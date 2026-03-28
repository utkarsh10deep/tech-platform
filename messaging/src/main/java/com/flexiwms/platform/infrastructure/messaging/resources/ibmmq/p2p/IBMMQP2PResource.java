package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.p2p;

import com.flexiwms.platform.infrastructure.resources.Resource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URISyntaxException;

public final class IBMMQP2PResource implements Resource {

    public static final String IBMMQ_P2P_SCHEME = "ibmmq-p2p";
    public static final String URI_FORMAT = "ibmmq-p2p://my-mq/queue?queueManager=<QMGR>&channel=<CHANNEL>";

    @Override
    public String getScheme() {
        return IBMMQ_P2P_SCHEME;
    }

    @Override
    public IBMMQP2PDefinition parse(final String uri) throws URISyntaxException {
        return IBMMQP2PDefinition.parse(uri);
    }
}
