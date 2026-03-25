package com.flexiwms.platform.infrastructure.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class NonTransientHelperExceptionTest {

    @Test
    void messageOnly() {
        NonTransientHelperException ex = new NonTransientHelperException("oops");
        assertEquals("oops", ex.getMessage());
    }

    @Test
    void messageAndCause() {
        Throwable cause = new IllegalStateException("root");
        NonTransientHelperException ex = new NonTransientHelperException("wrapped", cause);
        assertEquals("wrapped", ex.getMessage());
        assertSame(cause, ex.getCause());
    }
}
