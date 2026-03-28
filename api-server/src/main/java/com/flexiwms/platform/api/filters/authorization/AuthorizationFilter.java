package com.flexiwms.platform.api.filters.authorization;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.glassfish.jersey.server.ContainerRequest;

import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.IOException;

import static com.flexiwms.platform.infrastructure.healthcheck.Configuration.DEFAULT_HEALTH_ENDPOINT;

@Authorizer
public abstract class AuthorizationFilter implements ContainerRequestFilter {

    private static final Logger log = LogManager.getLogger(AuthorizationFilter.class);
    public static final String UNAUTHORIZED = "Unauthorized";

    @Override
    public void filter(ContainerRequestContext containerRequestContext) throws IOException {
        log.debug("Authorizing incoming request");
        final var path = ((ContainerRequest) containerRequestContext).getRequestUri().getPath();
        if (shouldNotByPass(path) && !authorize(containerRequestContext)) {
            containerRequestContext.abortWith(responseUnauthorized());
            log.warn("Authorization failed ");
        }
        log.debug("Authorizing completed Successfully ");
    }

    private boolean shouldNotByPass(String path) {
        return !(DEFAULT_HEALTH_ENDPOINT.equalsIgnoreCase(path)
                || "/swagger".equalsIgnoreCase(path)
                || "/swagger.json".equalsIgnoreCase(path)
                || "/swagger.yaml".equalsIgnoreCase(path));
    }

    public abstract boolean authorize(ContainerRequestContext context) throws IOException;

    private Response responseUnauthorized() {
        return Response.status(Response.Status.UNAUTHORIZED)
                .type(MediaType.TEXT_PLAIN_TYPE)
                .entity(UNAUTHORIZED)
                .build();
    }
}
