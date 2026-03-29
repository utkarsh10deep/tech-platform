package com.flexiwms.platform.infrastructure.persistence.resources.persistenceblackhole;

import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.blackhole.BlackHoleDefinition;

import java.net.URISyntaxException;

public class PersistenceBlackHoleDefinition extends BlackHoleDefinition {

    static {
        ResourceRegistry.registerOperation(PersistenceBlackHoleDefinition.class, PersistenceBlackHoleOperations::new);
    }

    public PersistenceBlackHoleDefinition(String name, boolean logWrite) {
        super(name, logWrite);
    }

    public static ResourceDefinition parse(final String uriString) throws URISyntaxException {
        BlackHoleDefinition bh = (BlackHoleDefinition) BlackHoleDefinition.parse(uriString);
        return new PersistenceBlackHoleDefinition(bh.getName(), bh.logWrite());
    }
}
