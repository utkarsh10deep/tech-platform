package com.flexiwms.platform.infrastructure.selector.mapselector;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.expression.Expression;
import com.flexiwms.platform.infrastructure.selector.InvalidSelectorException;
import com.flexiwms.platform.infrastructure.selector.Operator;
import com.flexiwms.platform.infrastructure.selector.Selector;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

public class MapSelector extends Selector {

    private static final String TRUE = "true";
    private static final String FALSE = "false";
    private static final String BACKTICK = "`";
    private static final String SPACE = " ";
    private final Expression expression;

    public static final MapSelector TRUE_SELECTOR = new MapSelector(true);
    public static final MapSelector FALSE_SELECTOR = new MapSelector(false);
    private String decoded;

    private MapSelector(final boolean truth) {
        super(truth ? TRUE : FALSE);

        decoded = getEncoded();
        expression = truth ? Expression.ALWAYS_TRUE : Expression.ALWAYS_FALSE;
    }

    protected MapSelector(final String encoded) {
        super(encoded);
        expression = createExpression();
    }

    public static MapSelector createInstance(final boolean truth) {
        return truth ? TRUE_SELECTOR : FALSE_SELECTOR;
    }

    public static MapSelector createInstance(final String encoded) {
        if (Strings.isNullOrEmpty(encoded)) {
            return TRUE_SELECTOR;
        }

        return new MapSelector(encoded);
    }

    @Override
    public String getDecoded() {
        return decoded;
    }

    private Expression createExpression() {
        final var encoded = getEncoded();
        final var expressionCreator = new ExpressionCreator();
        decoded = decode(encoded);
        try {
            return expressionCreator.createExpression(decoded);
        } catch (final InvalidSelectorException ex) {
            throw new NonTransientException(
                    String.format(
                            "Selector string is invalid. Error=%s, encoded=\"%s\", decoded=\"%s\", decoded pretty=\"%s\"",
                            ex.getMessage(),
                            getEncoded(),
                            decoded,
                            decodePretty(getEncoded())
                    )
            );
        }
    }

    public Expression getExpression() {
        return expression;
    }

    public static String decodePretty(final String encoded) {
        return decode(encoded)
                .replace(BACKTICK, SPACE)
                .replace(SPACE + SPACE, SPACE);
    }

    private static String decode(final String encoded) {
        final var decoded = new AtomicReference<>(encoded);
        Arrays.stream(Operator.values())
                .forEach((Operator op) ->
                        decoded.set(
                                decoded.get().replace(op.getValue(), String.format("`%s`", op.getSymbol()))
                        )
                );

        return decoded.get();
    }
}
