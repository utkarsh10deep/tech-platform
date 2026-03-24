package com.flexiwms.platform.infrastructure.selector;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;

public enum Operator {

    EQUALS("=", "-eq-"),
    NOT_EQUALS("<>", "-ne-"),
    LESS_THAN("<", "-lt-"),
    LESS_THAN_OR_EQUALS("<=", "-le-"),
    GREATER_THAN(">", "-gt-"),
    GREATER_THAN_OR_EQUALS(">=", "-ge-"),
    LIKE("~=", "-like-"),
    IN("IN", "-in-"),

    CONTAINS("CONTAINS", "-contains-"),
    CONTAINSALL("CONTAINSALL", "-containsall-"),

    AND("&", "-and-"),
    OR("|", "-or-"),
    NOT("!", "-not-"),
    IS_NULL("IS_NULL", "-isnull-"),

    OPEN("(", "("),
    CLOSE(")", ")");

    private final String symbol;
    private final String value;

    Operator(final String symbol, final String value) {
        this.symbol = symbol;
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public String getSymbol() {
        return symbol;
    }

    public static Operator fromSymbol(final String symbol) {
        switch (symbol.trim()) {
            case "=":
                return EQUALS;
            case "<>":
                return NOT_EQUALS;
            case "<":
                return LESS_THAN;
            case "<=":
                return LESS_THAN_OR_EQUALS;
            case ">":
                return GREATER_THAN;
            case ">=":
                return GREATER_THAN_OR_EQUALS;
            case "~=":
                return LIKE;
            case "IN":
                return IN;
            case "CONTAINS":
                return CONTAINS;
            case "CONTAINSALL":
                return CONTAINSALL;
            case "&":
                return AND;
            case "|":
                return OR;
            case "!":
                return NOT;
            case "IS_NULL":
                return IS_NULL;
            case "(":
                return OPEN;
            case ")":
                return CLOSE;
            default:
                throw new NonTransientException("Unknown symbol");
        }
    }
}
