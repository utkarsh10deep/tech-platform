package com.flexiwms.platform.infrastructure.messaging.resources.qtcp;

import com.flexiwms.platform.infrastructure.resources.Resource;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.net.URISyntaxException;

public final class QTCPResource implements Resource {
    static final String SCHEME = "qtcp";
    @Override
    public String getScheme() {
        return SCHEME;
    }

    @Override
    public ResourceDefinition parse(String uri) throws URISyntaxException {
        return QTCPDefinition.parse(uri);
    }
}
