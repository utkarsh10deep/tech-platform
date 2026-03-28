package com.flexiwms.platform.api.filters.authorization;

import javax.ws.rs.container.ContainerRequestContext;
import java.io.IOException;

public abstract class AuthorizationProcessor {

    protected abstract AuthorizationValidator getValidator();

    protected abstract AuthorizationEvaluator getEvaluator();

    public boolean authorizeRequestWith(ContainerRequestContext context) throws IOException {
        if (!getValidator().validate(context)) return false;
        return getEvaluator().evaluate(context);
    }
}
