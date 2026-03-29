package com.flexiwms.platform.api.filters.authorization;

import javax.ws.rs.container.ContainerRequestContext;

public interface AuthorizationValidator {
    boolean validate(ContainerRequestContext context);
}
