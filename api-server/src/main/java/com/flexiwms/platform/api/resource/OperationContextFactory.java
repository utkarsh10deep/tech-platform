package com.flexiwms.platform.api.resource;

import com.flexiwms.platform.infrastructure.operation.OperationContext;

import javax.inject.Inject;
import javax.ws.rs.container.ContainerRequestContext;
import java.util.function.Supplier;

import static com.flexiwms.platform.api.filters.ContextKeys.OPERATION_CONTEXT;

public class OperationContextFactory implements Supplier<OperationContext> {

    @Inject
    private ContainerRequestContext containerRequestContext;

    @Override
    public OperationContext get() {
        return (OperationContext) containerRequestContext.getProperty(OPERATION_CONTEXT);
    }
}
