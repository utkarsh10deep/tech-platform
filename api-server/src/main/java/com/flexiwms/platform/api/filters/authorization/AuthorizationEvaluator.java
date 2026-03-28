package com.flexiwms.platform.api.filters.authorization;

import java.io.IOException;
import javax.ws.rs.container.ContainerRequestContext;

public interface AuthorizationEvaluator {
    boolean evaluate(ContainerRequestContext context) throws IOException;
}
