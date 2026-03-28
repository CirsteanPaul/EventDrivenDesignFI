package org.subs.model;

public enum Operator {
    EQ("="), NEQ("!="), GT(">"), LT("<"), GTE(">="), LTE("<=");

    private final String symbol;

    Operator(String symbol) { this.symbol = symbol; }

    public String getSymbol() { return symbol; }
}
