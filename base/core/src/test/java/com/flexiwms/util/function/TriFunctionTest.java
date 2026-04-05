package com.flexiwms.util.function;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TriFunctionTest {

    @Test
    void apply_executesLambdaWithAllArguments() {
        TriFunction<Integer, Integer, Integer, Integer> plusThird = (a, b, c) -> a + b + c;
        TriFunction<String, String, String, String> join = (a, b, c) -> a + ":" + b + ":" + c;

        assertEquals(12, plusThird.apply(3, 4, 5));
        assertEquals("a:b:c", join.apply("a", "b", "c"));
    }
}
