package com.flexiwms.platform.infrastructure.expression;

import java.util.Map;

public class AndExpression implements Expression {

    private final Expression left;
    private final Expression right;

    public AndExpression(final Expression left, final Expression right) {
        this.left = left;
        this.right = right;
    }

    @Override
    public boolean evaluate(final Map<String, Object> map) {
        return left.evaluate(map) && right.evaluate(map);
    }
}
