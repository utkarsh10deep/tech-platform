package com.flexiwms.platform.infrastructure.resources;

import java.net.URISyntaxException;

public interface Resource {

    String getScheme();

    ResourceDefinition parse(String uri) throws URISyntaxException;
}
