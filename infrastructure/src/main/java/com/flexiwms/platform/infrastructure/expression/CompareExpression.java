package com.flexiwms.platform.infrastructure.expression;

import java.util.*;
import com.google.common.primitives.Ints;
import com.google.common.primitives.Longs;
import com.google.common.primitives.Doubles;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.selector.Operator;

public class CompareExpression implements Expression {

    private final Operator comparator;
    private final String key;
    private final Object value;

    public CompareExpression(final Operator comparator,
                             final String key,
                             final String value) {
        this(comparator, key, createTypedValue(value, comparator));
    }

    public CompareExpression(final Operator comparator,
                             final String key,
                             final Object value) {
        this.comparator = comparator;
        this.key = key;
        this.value = value;
    }

    public Operator getComparator() {
        return comparator;
    }

    public String getKey() {
        return key;
    }

    public Object getValue() {
        return value;
    }

    @Override
    public boolean evaluate(final Map<String, Object> map) {
        return evaluate(map.get(key), value);
    }

    private boolean evaluate(final Object left, final Object right) {
        switch (comparator) {

            case EQUALS:
                return Objects.equals(left, right);

            case NOT_EQUALS:
                return !Objects.equals(left, right);

            case LESS_THAN:
                return Optional.ofNullable(left)
                        .map(x -> ((Comparable) x).compareTo(right) < 0)
                        .orElse(false);

            case LESS_THAN_OR_EQUALS:
                return Optional.ofNullable(left)
                        .map(x -> ((Comparable) x).compareTo(right) <= 0)
                        .orElse(false);

            case GREATER_THAN:
                return Optional.ofNullable(left)
                        .map(x -> ((Comparable) x).compareTo(right) > 0)
                        .orElse(false);

            case GREATER_THAN_OR_EQUALS:
                return Optional.ofNullable(left)
                        .map(x -> ((Comparable) x).compareTo(right) >= 0)
                        .orElse(false);

            case LIKE:
                return Optional.ofNullable(left)
                        .map(x -> ((String) x).matches((String) right))
                        .orElse(false);

            case IN:
                return evaluateIn(left, (String) right);

            case CONTAINS:
                return evaluateContains((String) left, right);

            case CONTAINSALL:
                return evaluateContainsall((String) left, (String) right);

            case IS_NULL:
                return Objects.equals(left, null);

            default:
                throw new NonTransientException("Unsupported comparator: " + comparator);
        }
    }

    private boolean evaluateContains(String left, Object right) {
        List<Object> leftCollection =
                Arrays.stream(left.split(","))
                        .map(x -> createTypedValue(x, Operator.EQUALS))
                        .toList();

        return leftCollection.contains(right);
    }

    private boolean evaluateContainsall(String left, String right) {
        List<Object> leftCollection =
                Arrays.stream(left.split(","))
                        .map(x -> createTypedValue(x, Operator.EQUALS))
                        .toList();

        List<Object> rightCollection =
                Arrays.stream(right.split(","))
                        .map(x -> createTypedValue(x, Operator.EQUALS))
                        .toList();

        return leftCollection.containsAll(rightCollection);
    }

    private boolean evaluateIn(final Object left, final String right) {
        return (boolean) Arrays
                .stream(right.split(","))
                .map(x -> (Object) x)
                .reduce(false,
                        (result, val) ->
                                (boolean) result ||
                                        Objects.equals(left,
                                                createTypedValue((String) val, Operator.EQUALS)));
    }

    private static Object createTypedValue(String value, final Operator operator) {

        if (value == null) {
            return null;
        }

        // Do not change anything about the value when applied to the IN operator.
        // The evaluation of the operator will call this method again on the
        // individual items in the list and conversions will happen then.
        if (operator == Operator.IN) {
            return value;
        }

        if (value.contains(",")) {
            return value.replace("\"", "");
        }

        if (value.startsWith("\"")) {
            return value.replace("\"", "");
        }

        value = value.trim();

        Object result = Ints.tryParse(value);
        if (result != null) {
            return result;
        }

        result = Longs.tryParse(value);
        if (result != null) {
            return result;
        }

        result = Doubles.tryParse(value);
        if (result != null) {
            return result;
        }

        if ("true".equals(value) || "false".equals(value)) {
            return Boolean.parseBoolean(value);
        }

        return value;
    }
}
