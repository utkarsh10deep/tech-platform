package com.flexiwms.platform.api;

import com.flexiwms.platform.api.resource.FilterUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.ws.rs.container.ContainerRequestContext;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppConstantsAndFilterUtilTest {

    @Mock
    private ContainerRequestContext requestContext;

    @Test
    void appConstants_cannotBeInstantiated() throws Exception {
        Constructor<AppConstants> c = AppConstants.class.getDeclaredConstructor();
        c.setAccessible(true);
        InvocationTargetException ex = assertThrows(InvocationTargetException.class, c::newInstance);
        assertTrue(ex.getCause() instanceof UnsupportedOperationException);
    }

    @Test
    void filterUtil_bypassCheck_trueWhenPropertyTrue() {
        when(requestContext.getProperty(FilterUtil.BYPASS_PROPERTY)).thenReturn(Boolean.TRUE);
        assertTrue(FilterUtil.bypassCheck(requestContext));
    }

    @Test
    void filterUtil_bypassCheck_falseWhenMissing() {
        when(requestContext.getProperty(FilterUtil.BYPASS_PROPERTY)).thenReturn(null);
        assertFalse(FilterUtil.bypassCheck(requestContext));
    }

    @Test
    void constants_values() {
        assertEquals("Content-Type", AppConstants.CONTENT_TYPE);
        assertEquals("application/json", AppConstants.APPLICATION_JSON);
        assertEquals(5001, AppConstants.GENERIC_APP_ERROR_CODE);
    }
}
