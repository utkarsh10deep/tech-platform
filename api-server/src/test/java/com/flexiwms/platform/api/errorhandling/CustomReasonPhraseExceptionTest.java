package com.flexiwms.platform.api.errorhandling;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CustomReasonPhraseExceptionTest {

    @Test
    void exposesBusinessCodeAndMessage() {
        CustomReasonPhraseException ex = new CustomReasonPhraseException(42, "reason");
        assertEquals(42, ex.getBusinessCode());
        assertEquals("reason", ex.getMessage());
    }
}
