package org.subs.model;

import java.util.Map;
import java.util.StringJoiner;

public record Publication(Map<String, Object> fields) {

    @Override
    public String toString() {
        StringJoiner sj = new StringJoiner(";", "{", "}");
        fields.forEach((k, v) -> {
            String val = v instanceof String ? "\"" + v + "\"" : String.valueOf(v);
            sj.add("(" + k + "," + val + ")");
        });
        return sj.toString();
    }
}
