package com.flexiwms.platform.api.resource;

import com.flexiwms.platform.infrastructure.operation.OperationContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.ws.rs.container.ContainerRequestContext;
import java.lang.reflect.Field;

import static com.flexiwms.platform.api.filters.ContextKeys.OPERATION_CONTEXT;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OperationContextFactoryTest {

    @Mock
    private ContainerRequestContext containerRequestContext;

    @Mock
    private OperationContext operationContext;

    @Test
    void get_returnsOperationContextFromRequestProperty() throws Exception {
        when(containerRequestContext.getProperty(OPERATION_CONTEXT)).thenReturn(operationContext);
        OperationContextFactory factory = new OperationContextFactory();
        Field f = OperationContextFactory.class.getDeclaredField("containerRequestContext");
        f.setAccessible(true);
        f.set(factory, containerRequestContext);
        assertSame(operationContext, factory.get());
    }
}
