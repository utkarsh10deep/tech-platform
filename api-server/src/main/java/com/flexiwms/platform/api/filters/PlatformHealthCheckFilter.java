package com.flexiwms.platform.api.filters;

import com.codahale.metrics.health.HealthCheckRegistry;
import com.flexiwms.platform.api.resource.FilterUtil;

import javax.annotation.Priority;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.PreMatching;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.Provider;
import java.io.IOException;

import static com.flexiwms.platform.api.filters.FilterPriorities.BYPASS;

@Provider
@PreMatching
@Priority(BYPASS)
public final class PlatformHealthCheckFilter implements ContainerRequestFilter {

    private HealthCheckRegistry registry;
    public static String DEFAULT_CHECK_ENDPOINT = "platform/health";

    public PlatformHealthCheckFilter(HealthCheckRegistry registry) {
        this.registry = registry;
    }

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        final var uriInfo = requestContext.getUriInfo();
        final var path = uriInfo.getPath();
        if (path.equals(DEFAULT_CHECK_ENDPOINT)) {
            final var status = registry.runHealthChecks().entrySet();
            final var response =
                    Response
                            .status(Response.Status.OK)
                            .entity(status)
                            .build();

            requestContext.setProperty(FilterUtil.BYPASS_PROPERTY, true);
            requestContext.abortWith(response);
        }
    }
}
