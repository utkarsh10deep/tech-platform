package com.flexiwms.platform.api.filters;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ContextKeysTest {

    @Test
    void contextKeys_constants() {
        assertEquals("OperationContext", ContextKeys.OPERATION_CONTEXT);
        assertEquals("OperationInfo", ContextKeys.OPERATION_INFO);
        assertEquals("BypassMetrics", ContextKeys.BYPASS_METRICS);
    }
}
