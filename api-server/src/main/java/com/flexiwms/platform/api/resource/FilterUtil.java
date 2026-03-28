package com.flexiwms.platform.api.resource;

import javax.ws.rs.container.ContainerRequestContext;
import java.util.Optional;

public final class FilterUtil {

    public static final String BYPASS_PROPERTY = "bypass";

    private FilterUtil() {
        throw new UnsupportedOperationException("Static member utility class, can't be instantiated");
    }

    public static boolean bypassCheck(ContainerRequestContext requestContext) {
        return Optional
                .ofNullable(requestContext.getProperty(BYPASS_PROPERTY))
                .map(Boolean.class::cast)
                .orElse(false);
    }
}
