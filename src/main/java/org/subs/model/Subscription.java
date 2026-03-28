package org.subs.model;

import java.util.List;
import java.util.StringJoiner;

public record Subscription(List<Predicate> predicates) {

    @Override
    public String toString() {
        StringJoiner sj = new StringJoiner(";", "{", "}");
        predicates.forEach(p -> sj.add(p.toString()));
        return sj.toString();
    }
}
