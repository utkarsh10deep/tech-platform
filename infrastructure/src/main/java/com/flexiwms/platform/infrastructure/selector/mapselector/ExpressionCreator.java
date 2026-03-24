package com.flexiwms.platform.infrastructure.selector.mapselector;

import java.util.Set;


import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.expression.AndExpression;
import com.flexiwms.platform.infrastructure.expression.BooleanExpression;
import com.flexiwms.platform.infrastructure.expression.CompareExpression;
import com.flexiwms.platform.infrastructure.expression.Expression;
import com.flexiwms.platform.infrastructure.expression.NotExpression;
import com.flexiwms.platform.infrastructure.expression.OrExpression;
import com.flexiwms.platform.infrastructure.selector.InvalidSelectorException;
import com.flexiwms.platform.infrastructure.selector.Operator;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;



public class ExpressionCreator {

        private static final Set<String> operators;
        private static final String BACKTICK = "`";

        static {
            operators = Arrays.stream(Operator.values())
                    .map(Operator::getSymbol)
                    .collect(Collectors.toSet());
        }

        public Expression createExpression(final String decoded) throws InvalidSelectorException {
            final var tokens = createTokens(decoded);
            final var expression = createPostfixExpression(tokens);

            var invalidError = (String) null;
            final var operations = new ArrayList<Expression>();
            final var operands = new ArrayList<String>(2);
            var index = -1;

            do {
                index++;
                final var token = expression.get(index);

                if (operators.contains(token)) {

                    if (token.equals(Operator.NOT.getSymbol())) {
                        switch (operands.size()) {
                            case 0: {
                                final var lastIndex = operations.size() - 1;
                                final var operation = new NotExpression(operations.get(lastIndex));
                                operations.set(lastIndex, operation);
                                continue;
                            }
                            case 1: {
                                final var operation = new NotExpression(new BooleanExpression(operands.get(0)));
                                operations.add(operation);
                                continue;
                            }
                            default:
                                invalidError = String.format("NOT operator encountered incorrect operands at token number=%d", index);
                        }
                    } else {
                        if (operands.size() == 2) {
                            final var operator = Operator.fromSymbol(token);
                            final var operation = new CompareExpression(operator, operands.get(0), operands.get(1));
                            operations.add(operation);
                            operands.clear();
                        } else if (operations.size() > 1) {
                            final var operator = Operator.fromSymbol(token);
                            switch (operator) {
                                case AND: {
                                    final var operation = new AndExpression(
                                            operations.get(operations.size() - 2),
                                            operations.get(operations.size() - 1)
                                    );
                                    operations.remove(operations.size() - 1);
                                    operations.remove(operations.size() - 1);
                                    operations.add(operation);
                                    break;
                                }
                                case OR: {
                                    final var operation = new OrExpression(
                                            operations.get(operations.size() - 2),
                                            operations.get(operations.size() - 1)
                                    );
                                    operations.remove(operations.size() - 1);
                                    operations.remove(operations.size() - 1);
                                    operations.add(operation);
                                    break;
                                }
                                default:
                                    invalidError = String.format(
                                            "Syntax error: Operator=\"%s\" is not valid at this location for token number=%d",
                                            token,
                                            index
                                    );
                                    break;
                            }
                        } else if (operands.size() == 1 && Operator.fromSymbol(token) == Operator.IS_NULL) {
                            final var operation = new CompareExpression(Operator.IS_NULL, operands.get(0), null);
                            operations.add(operation);
                            operands.clear();
                        } else {
                            invalidError = String.format(
                                    "Syntax error: Token=\"%s\" is not valid at this location for token number=%d",
                                    token,
                                    index
                            );
                            break;
                        }
                    }

                } else {
                    operands.add(token);
                }

            } while (invalidError == null && index < expression.size() - 1);

            if (operations.size() != 1) {
                invalidError = "Syntax error: Invalid selector string caused mismatch in creating the expression to evaluate";
            }

            if (invalidError != null) {
                throw new InvalidSelectorException(invalidError);
            }

            return operations.get(0);
        }

        public List<String> createPostfixExpression(final List<String> tokens) {
            final var result = new ArrayList<String>();
            final var deque = new ArrayDeque<String>();

            for (final var token : tokens) {
                if (!operators.contains(token)) {
                    result.add(token);
                } else if (token.equals(Operator.OPEN.getSymbol())) {
                    deque.addFirst(token);
                } else if (token.equals(Operator.CLOSE.getSymbol())) {
                    while (!deque.isEmpty() && !deque.getFirst().equals(Operator.OPEN.getSymbol())) {
                        result.add(deque.removeFirst());
                    }
                    deque.removeFirst();
                } else {
                    while (!deque.isEmpty() && getPrecedence(token) <= getPrecedence(deque.getFirst())) {
                        result.add(deque.removeFirst());
                    }
                    deque.addFirst(token);
                }
            }

            while (!deque.isEmpty()) {
                result.add(deque.removeFirst());
            }

            return result.stream()
                    .map(String::trim)
                    .toList();
        }

        private List<String> createTokens(final String decoded) {
            return Arrays.stream(decoded.split(BACKTICK))
                    .map(String::trim)
                    .filter(s -> !Strings.isNullOrEmpty(s))
                    .toList();
        }

        private int getPrecedence(final String symbol) {
            final var operator = Operator.fromSymbol(symbol);

            switch (operator) {
                case AND:
                case OR:
                    return 1;
                case NOT:
                    return 2;
                case EQUALS:
                case NOT_EQUALS:
                case LESS_THAN:
                case LESS_THAN_OR_EQUALS:
                case GREATER_THAN:
                case GREATER_THAN_OR_EQUALS:
                case LIKE:
                case IN:
                case IS_NULL:
                case CONTAINS:
                case CONTAINSALL:
                    return 3;
                default:
                    return -1;
            }
        }
    }
}
