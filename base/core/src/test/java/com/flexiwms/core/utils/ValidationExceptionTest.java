package com.flexiwms.core.utils;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ValidationExceptionTest {

    @Test
    void messageAndToString_includeAllValidationMessages() {
        var messages = List.of("id missing", "facility invalid");
        var ex = new ValidationException(messages);

        assertEquals(messages, ex.getExceptionMessages());
        assertEquals("{id missing|facility invalid}", ex.getMessage());
        assertEquals("{id missing|facility invalid}", ex.toString());
    }
}
