package com.flexiwms.platform.infrastructure.resources;

public interface Resource {

    String getScheme();

    ResourceDefinition parse(String uri);
}
