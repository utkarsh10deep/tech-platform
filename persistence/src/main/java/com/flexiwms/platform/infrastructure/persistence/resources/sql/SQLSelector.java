package com.flexiwms.platform.infrastructure.persistence.resources.sql;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.selector.Operator;
import com.flexiwms.platform.infrastructure.selector.Selector;

import java.util.Arrays;

public class SQLSelector extends Selector {

    enum UnSupportedOperators {
        CONTAINS(Operator.CONTAINS),
        CONTAINSALL(Operator.CONTAINSALL);

        Operator operator;

        UnSupportedOperators(Operator operator) {
            this.operator = operator;
        }
    }

    private final String decoded;

    public SQLSelector(final String encoded) {
        super(encoded);
        decoded = decode();
    }

    private String decode() {
        final var encoded = getEncoded();
        if (Strings.isNullOrEmpty(encoded)) {
            return null;
        }

        boolean isInvalidExpression = Arrays.stream(UnSupportedOperators.values())
                .anyMatch(unsupported -> encoded.contains(unsupported.operator.getValue()));

        if (isInvalidExpression) {
            throw new UnsupportedOperationException(
                    "Decode String has operators not supported by SQLSelector");
        }

        return encoded
                .replace(Operator.AND.getValue(), " AND ")
                .replace(Operator.OR.getValue(), " OR ")
                .replace(Operator.NOT.getValue(), " NOT ")
                .replace(Operator.IS_NULL.getValue(), " IS NULL ")
                .replace(Operator.EQUALS.getValue(), " = ")
                .replace(Operator.NOT_EQUALS.getValue(), " <> ")
                .replace(Operator.LESS_THAN.getValue(), " < ")
                .replace(Operator.LESS_THAN_OR_EQUALS.getValue(), " <= ")
                .replace(Operator.GREATER_THAN.getValue(), " > ")
                .replace(Operator.GREATER_THAN_OR_EQUALS.getValue(), " >= ")
                .replace(Operator.LIKE.getValue(), " LIKE ")
                .replace(Operator.IN.getValue(), " IN ");
    }

    @Override
    public String getDecoded() {
        return decoded;
    }
}
