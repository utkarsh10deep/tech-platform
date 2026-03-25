package com.flexiwms.platform.infrastructure.exceptions;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.config.Configurator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class BasicDisruptorExceptionHandlerTest {

    @BeforeAll
    static void muteDisruptorHandlerLogging() {
        Configurator.setLevel(LogManager.getLogger(BasicDisruptorExceptionHandler.class).getName(), Level.OFF);
    }

    @Test
    void handlerMethodsDoNotThrow() {
        BasicDisruptorExceptionHandler<String> h = new BasicDisruptorExceptionHandler<>();
        assertDoesNotThrow(() -> h.handleEventException(new RuntimeException("x"), 1L, "event"));
        assertDoesNotThrow(() -> h.handleOnStartException(new IllegalStateException()));
        assertDoesNotThrow(() -> h.handleOnShutdownException(new IllegalStateException()));
    }
}
