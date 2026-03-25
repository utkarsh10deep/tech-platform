package com.flexiwms.platform.infrastructure.expression;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BooleanExpressionTest {

    @Test
    void evaluate_trueWhenKeyMapsToTrue() {
        BooleanExpression e = new BooleanExpression("flag");
        assertTrue(e.evaluate(Map.of("flag", true)));
    }

    @Test
    void evaluate_falseWhenMissingOrFalse() {
        BooleanExpression e = new BooleanExpression("flag");
        assertFalse(e.evaluate(Map.of()));
        assertFalse(e.evaluate(Map.of("flag", false)));
    }

    @Test
    void getKey() {
        assertEquals("k", new BooleanExpression("k").getKey());
    }
}
