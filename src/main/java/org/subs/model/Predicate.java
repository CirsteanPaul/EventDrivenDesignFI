package org.subs.model;

public record Predicate(String field, Operator operator, Object value) {

    @Override
    public String toString() {
        String val = value instanceof String ? "\"" + value + "\"" : String.valueOf(value);
        return "(" + field + "," + operator.getSymbol() + "," + val + ")";
    }
}
