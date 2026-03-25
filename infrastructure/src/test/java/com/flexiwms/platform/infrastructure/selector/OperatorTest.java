package com.flexiwms.platform.infrastructure.selector;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OperatorTest {

    @Test
    void fromSymbol_recognizesOperators() {
        assertEquals(Operator.EQUALS, Operator.fromSymbol("="));
        assertEquals(Operator.NOT_EQUALS, Operator.fromSymbol("<>"));
        assertEquals(Operator.AND, Operator.fromSymbol("&"));
        assertEquals(Operator.OPEN, Operator.fromSymbol("("));
        assertEquals(Operator.IS_NULL, Operator.fromSymbol("IS_NULL"));
    }

    @Test
    void fromSymbol_trimsWhitespace() {
        assertEquals(Operator.EQUALS, Operator.fromSymbol("  =  "));
    }

    @Test
    void fromSymbol_unknown_throwsNonTransient() {
        assertThrows(NonTransientException.class, () -> Operator.fromSymbol("??"));
    }

    @Test
    void gettersExposeSymbolAndValue() {
        assertEquals("=", Operator.EQUALS.getSymbol());
        assertEquals("-eq-", Operator.EQUALS.getValue());
    }
}
