package com.flexiwms.platform.infrastructure.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IsolationBoundaryTagTest {

    @Test
    void gettersReturnConstructorArgs() {
        IsolationBoundaryTag tag = new IsolationBoundaryTag("tenant", "acme");
        assertEquals("tenant", tag.getKey());
        assertEquals("acme", tag.getValue());
    }
}
