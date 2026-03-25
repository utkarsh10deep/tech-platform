package com.flexiwms.platform.infrastructure.expression;

import java.util.Map;

@FunctionalInterface
public interface Expression {
    Expression ALWAYS_TRUE = __ -> true;
    Expression ALWAYS_FALSE = __ -> false;

    boolean evaluate(final Map<String, Object> map);
}
