package com.flexiwms.platform.infrastructure.persistence.resources.persistenceblackhole;

import com.flexiwms.platform.infrastructure.resources.Resource;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.net.URISyntaxException;

public class PersistenceBlackHoleResource implements Resource {

    private static final String PERSISTENCE_BLACK_HOLE = "blackhole";

    @Override
    public String getScheme() {
        return PERSISTENCE_BLACK_HOLE;
    }

    @Override
    public ResourceDefinition parse(String uri) throws URISyntaxException {
        return PersistenceBlackHoleDefinition.parse(uri);
    }
}
