package com.flexiWMS.common.auth.filter.consumer;

import com.flexiwms.platform.api.filters.authorization.AuthorizationFilter;
import com.flexiwms.platform.api.filters.authorization.AuthorizationProcessor;

import javax.annotation.Priority;
import javax.ws.rs.container.ContainerRequestContext;
import java.io.IOException;

import static javax.ws.rs.Priorities.AUTHORIZATION;

@Priority(AUTHORIZATION)
public class ConsumerIDAuthorizationFilter extends AuthorizationFilter {

    public static final String CONSUMER_ID_HEADER = "WM_CONSUMER.ID";

    @Override
    public boolean authorize(ContainerRequestContext context) throws IOException {
        AuthorizationProcessor authorizationProcessor = ConsumerIDAuthorizationProcessor.getInstance();
        return authorizationProcessor.authorizeRequestWith(context);
    }
}
