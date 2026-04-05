package com.flexiwms.common.utils;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandlerHelperTest {

    @Test
    void checkIfPresent_handlesNullsAndOptionals() {
        assertFalse(HandlerHelper.checkIfPresent(null));
        assertFalse(HandlerHelper.checkIfPresent(Optional.empty()));
        assertTrue(HandlerHelper.checkIfPresent(Optional.of("value")));
        assertTrue(HandlerHelper.checkIfPresent("value"));
    }
}
