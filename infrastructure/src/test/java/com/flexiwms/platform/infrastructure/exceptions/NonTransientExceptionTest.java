package com.flexiwms.platform.infrastructure.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class NonTransientExceptionTest {

    @Test
    void constructors() {
        NonTransientException a = new NonTransientException("m");
        assertEquals("m", a.getMessage());

        Throwable t = new IllegalArgumentException();
        NonTransientException b = new NonTransientException(t);
        assertSame(t, b.getCause());

        NonTransientException c = new NonTransientException("x", t);
        assertEquals("x", c.getMessage());
        assertSame(t, c.getCause());

        byte[] err = {1, 2, 3};
        NonTransientException d = new NonTransientException("e", err);
        assertArrayEquals(err, d.getError());
    }
}
