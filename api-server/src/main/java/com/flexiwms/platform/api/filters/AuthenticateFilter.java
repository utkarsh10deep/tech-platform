package com.flexiwms.platform.api.filters;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import java.io.IOException;
import java.util.List;

@Authenticator
public abstract class AuthenticateFilter implements ContainerRequestFilter {

    private static final Logger log = LogManager.getLogger(AuthenticateFilter.class);

    public static final String UNAUTHORIZED = "Unauthorized";

    @Override
    public final void filter(ContainerRequestContext context) throws IOException {
        log.debug("Authenticating incoming request");
        if (!authenticate(context)) {
            log.warn("Authentication failed for incoming request");
            context.abortWith(responseUnauthorized());
        }
    }

    public abstract boolean authenticate(ContainerRequestContext context);

    protected String extractParam(ContainerRequestContext context, String param) {
        final UriInfo uriInfo = context.getUriInfo();
        final List<String> user = uriInfo.getQueryParameters().get(param);
        return CollectionUtils.isEmpty(user) ? null : String.valueOf(user.get(0));
    }

    protected Response responseMissingParameter(String name) {
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.TEXT_PLAIN_TYPE)
                .entity("Parameter '" + name + "' is required.")
                .build();
    }

    private Response responseUnauthorized() {
        return Response.status(Response.Status.UNAUTHORIZED)
                .type(MediaType.TEXT_PLAIN_TYPE)
                .entity(UNAUTHORIZED)
                .build();
    }
}
