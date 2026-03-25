package com.flexiwms.platform.infrastructure.expression;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.selector.Operator;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompareExpressionTest {

    @Test
    void equals_and_notEquals() {
        CompareExpression eq = new CompareExpression(Operator.EQUALS, "n", "5");
        assertTrue(eq.evaluate(Map.of("n", 5)));
        assertFalse(eq.evaluate(Map.of("n", 4)));

        CompareExpression ne = new CompareExpression(Operator.NOT_EQUALS, "n", "5");
        assertTrue(ne.evaluate(Map.of("n", 4)));
        assertFalse(ne.evaluate(Map.of("n", 5)));
    }

    @Test
    void numericComparisons() {
        assertTrue(new CompareExpression(Operator.LESS_THAN, "n", "10").evaluate(Map.of("n", 5)));
        assertTrue(new CompareExpression(Operator.GREATER_THAN, "n", "1").evaluate(Map.of("n", 5)));
    }

    @Test
    void isNull() {
        assertTrue(new CompareExpression(Operator.IS_NULL, "n", "ignored").evaluate(Map.of()));
        assertFalse(new CompareExpression(Operator.IS_NULL, "n", "ignored").evaluate(Map.of("n", 1)));
    }

    @Test
    void like_usesRegex() {
        CompareExpression e = new CompareExpression(Operator.LIKE, "s", "a.*");
        assertTrue(e.evaluate(Map.of("s", "abc")));
        assertFalse(e.evaluate(Map.of("s", "xyz")));
    }

    @Test
    void unsupportedComparator_throws() {
        CompareExpression e = new CompareExpression(Operator.AND, "k", "v");
        assertThrows(NonTransientException.class, () -> e.evaluate(Map.of("k", "v")));
    }
}
