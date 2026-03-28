package com.flexiwms.platform.api.filters;

import javax.annotation.Priority;
import javax.ws.rs.container.ContainerRequestContext;

import static javax.ws.rs.Priorities.AUTHENTICATION;

@Authenticator
@Priority(AUTHENTICATION)
public class AuthenticateFilterImpl extends AuthenticateFilter{
    @Override
    public boolean authenticate(ContainerRequestContext context) {
        return true;
    }
}
