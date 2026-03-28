package org.subs.generator;

import org.subs.model.Publication;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class PublicationGenerator {

    public static List<Publication> generate(int count) {
        List<Publication> pubs = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            pubs.add(generateOne());
        }
        return pubs;
    }

    public static Publication generateOne() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("company", GeneratorConfig.COMPANIES.get(r.nextInt(GeneratorConfig.COMPANIES.size())));
        fields.put("value", Math.round(r.nextDouble(GeneratorConfig.VALUE_MIN, GeneratorConfig.VALUE_MAX) * 100.0) / 100.0);
        fields.put("drop", Math.round(r.nextDouble(GeneratorConfig.DROP_MIN, GeneratorConfig.DROP_MAX) * 100.0) / 100.0);
        fields.put("variation", Math.round(r.nextDouble(GeneratorConfig.VARIATION_MIN, GeneratorConfig.VARIATION_MAX) * 100.0) / 100.0);
        fields.put("date", GeneratorConfig.DATES.get(r.nextInt(GeneratorConfig.DATES.size())));
        return new Publication(fields);
    }
}
