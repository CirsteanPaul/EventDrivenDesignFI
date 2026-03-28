package org.subs.generator;

import org.subs.model.Operator;
import org.subs.model.Predicate;
import org.subs.model.Subscription;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class SubscriptionGenerator {

    // Pre-computed matrices: [subIndex][fieldIndex]
    private final boolean[][] fieldPresence;
    private final boolean[][] useEquality;
    private final int count;

    public SubscriptionGenerator(int count, GeneratorConfig config) {
        this.count = count;

        List<String> fields = GeneratorConfig.FIELDS;
        int numFields = fields.size();

        // Pre-compute field presence matrix
        fieldPresence = new boolean[count][numFields];
        useEquality = new boolean[count][numFields];

        for (int f = 0; f < numFields; f++) {
            String field = fields.get(f);
            int presentCount = (int) (config.getFieldFrequency(field) * count);
            int eqCount = (int) (config.getEqualityFrequency(field) * presentCount);

            // Fill presence: first presentCount entries are true
            boolean[] presenceCol = new boolean[count];
            Arrays.fill(presenceCol, 0, presentCount, true);
            shuffle(presenceCol);

            // Fill equality: among present entries, first eqCount are true
            boolean[] eqCol = new boolean[count];
            int assigned = 0;
            for (int s = 0; s < count && assigned < eqCount; s++) {
                if (presenceCol[s]) {
                    eqCol[s] = true;
                    assigned++;
                }
            }
            // Shuffle equality among present entries only
            shuffleAmongTrue(eqCol, presenceCol);

            for (int s = 0; s < count; s++) {
                fieldPresence[s][f] = presenceCol[s];
                useEquality[s][f] = eqCol[s];
            }
        }
    }

    /**
     * Generate subscriptions for index range [from, to). Thread-safe — no shared mutable state.
     */
    public List<Subscription> generate(int from, int to) {
        List<Subscription> subs = new ArrayList<>(to - from);
        ThreadLocalRandom r = ThreadLocalRandom.current();
        List<String> fields = GeneratorConfig.FIELDS;

        for (int s = from; s < to; s++) {
            List<Predicate> predicates = new ArrayList<>();
            for (int f = 0; f < fields.size(); f++) {
                if (!fieldPresence[s][f]) continue;

                String field = fields.get(f);
                Operator op;
                if (useEquality[s][f]) {
                    op = Operator.EQ;
                } else {
                    Operator[] nonEq = GeneratorConfig.getNonEqualityOperators(field);
                    op = nonEq[r.nextInt(nonEq.length)];
                }
                Object value = randomValue(field, r);
                predicates.add(new Predicate(field, op, value));
            }
            // Ensure at least one predicate
            if (predicates.isEmpty()) {
                String field = fields.get(r.nextInt(fields.size()));
                predicates.add(new Predicate(field, Operator.EQ, randomValue(field, r)));
            }
            subs.add(new Subscription(predicates));
        }
        return subs;
    }

    public int getCount() { return count; }

    private static Object randomValue(String field, ThreadLocalRandom r) {
        return switch (field) {
            case "company" -> GeneratorConfig.COMPANIES.get(r.nextInt(GeneratorConfig.COMPANIES.size()));
            case "date" -> GeneratorConfig.DATES.get(r.nextInt(GeneratorConfig.DATES.size()));
            case "value" -> Math.round(r.nextDouble(GeneratorConfig.VALUE_MIN, GeneratorConfig.VALUE_MAX) * 100.0) / 100.0;
            case "drop" -> Math.round(r.nextDouble(GeneratorConfig.DROP_MIN, GeneratorConfig.DROP_MAX) * 100.0) / 100.0;
            case "variation" -> Math.round(r.nextDouble(GeneratorConfig.VARIATION_MIN, GeneratorConfig.VARIATION_MAX) * 100.0) / 100.0;
            default -> throw new IllegalArgumentException("Unknown field: " + field);
        };
    }

    private static void shuffle(boolean[] arr) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = arr.length - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            boolean tmp = arr[i]; arr[i] = arr[j]; arr[j] = tmp;
        }
    }

    /** Shuffle values in arr only at positions where mask is true. */
    private static void shuffleAmongTrue(boolean[] arr, boolean[] mask) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        // Collect indices where mask is true
        int[] indices = new int[mask.length];
        int n = 0;
        for (int i = 0; i < mask.length; i++) {
            if (mask[i]) indices[n++] = i;
        }
        // Fisher-Yates on those indices
        for (int i = n - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            boolean tmp = arr[indices[i]]; arr[indices[i]] = arr[indices[j]]; arr[indices[j]] = tmp;
        }
    }
}
