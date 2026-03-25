package com.flexiwms.platform.infrastructure.expression;

import java.util.Map;

public class NotExpression implements Expression {
    private final Expression right;
    public NotExpression(final Expression right) {
        this.right = right;
    }

    @Override
    public boolean evaluate(final Map<String, Object> map) {
        return !right.evaluate(map);
    }
}
