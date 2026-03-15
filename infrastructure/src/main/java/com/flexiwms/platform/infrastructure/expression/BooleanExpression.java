package com.flexiwms.platform.infrastructure.expression;

import java.util.Map;
import java.util.Optional;

public class BooleanExpression implements Expression {

    private final String key;

    public BooleanExpression(final String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

    @Override
    public boolean evaluate(final Map<String, Object> map) {
        return Optional
                .ofNullable(map.get(key))
                .map(b -> (Boolean) b)
                .orElse(false);
    }
}
