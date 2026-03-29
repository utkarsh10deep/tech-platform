package com.flexiwms.platform.infrastructure.persistence.resources.sql;

import com.flexiwms.platform.infrastructure.resources.Resource;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.net.URISyntaxException;

public class SQLResource implements Resource {

    private static final String SCHEME = "sql";

    @Override
    public String getScheme() {
        return SCHEME;
    }

    @Override
    public ResourceDefinition parse(String uri) throws URISyntaxException {
        return SQLDefinition.parse(uri);
    }
}
