package org.subs;

import org.subs.generator.GeneratorConfig;
import org.subs.generator.ParallelGenerator;
import org.subs.generator.PublicationGenerator;
import org.subs.model.Operator;
import org.subs.model.Predicate;
import org.subs.model.Publication;
import org.subs.model.Subscription;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

public class Main {

    private static final int[] BENCH_THREADS = {1, 4, 8};
    private static final int[] BENCH_COUNTS = {10_000, 100_000, 1_000_000, 10_000_000};

    private static final int VERIFY_RUNS = 10;

    public static void main(String[] args) throws Exception {
        if (args.length >= 1 && args[0].equals("--benchmark")) {
            runBenchmark();
            return;
        }
        if (args.length >= 1 && args[0].equals("--verify")) {
            String configPath = "generator.properties";
            for (int i = 1; i < args.length - 1; i++) {
                if (args[i].equals("--config")) configPath = args[i + 1];
            }
            runVerification(GeneratorConfig.fromFile(configPath));
            return;
        }

        // Config file mode: --config <path> or default generator.properties
        String configPath = "generator.properties";
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals("--config")) configPath = args[i + 1];
        }

        GeneratorConfig config = GeneratorConfig.fromFile(configPath);
        ParallelGenerator gen = new ParallelGenerator(config.getThreads());

        System.out.println("Generating " + config.getPublications() + " publications, "
                + config.getSubscriptions() + " subscriptions (" + config.getThreads() + " threads)...");

        long t0 = System.currentTimeMillis();
        List<Publication> pubs = gen.generatePublications(config.getPublications());
        long t1 = System.currentTimeMillis();
        List<Subscription> subs = gen.generateSubscriptions(config.getSubscriptions(), config);
        long t2 = System.currentTimeMillis();

        writeToFile(pubs, config.getPubFile());
        writeToFile(subs, config.getSubFile());

        System.out.println("Publications → " + config.getPubFile() + " (" + (t1 - t0) + " ms)");
        System.out.println("Subscriptions → " + config.getSubFile() + " (" + (t2 - t1) + " ms)");

        printFrequencyReport(subs, config);
    }

    private static void runBenchmark() throws Exception {
        System.out.println("=== Generator Benchmark ===\n");
        GeneratorConfig config = GeneratorConfig.defaultConfig();

        System.out.printf("%-12s %-10s %-20s %-20s%n", "Threads", "Count", "Pubs (ms)", "Subs (ms)");
        System.out.println("-".repeat(65));

        for (int count : BENCH_COUNTS) {
            for (int threads : BENCH_THREADS) {
                ParallelGenerator gen = new ParallelGenerator(threads);

                long t0 = System.currentTimeMillis();
                gen.generatePublications(count);
                long pubTime = System.currentTimeMillis() - t0;

                long t1 = System.currentTimeMillis();
                gen.generateSubscriptions(count, config);
                long subTime = System.currentTimeMillis() - t1;

                System.out.printf("%-12d %-10d %-20d %-20d%n", threads, count, pubTime, subTime);
            }
        }

        System.out.println("\nSample publication: " + PublicationGenerator.generateOne());
    }

    private static <T> void writeToFile(List<T> items, String filename) throws IOException {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(filename))) {
            for (T item : items) {
                w.write(item.toString());
                w.newLine();
            }
        }
    }

    private static void printFrequencyReport(List<Subscription> subs, GeneratorConfig config) {
        int total = subs.size();
        System.out.println("\n=== Frequency Verification ===\n");
        System.out.printf("%-12s %-18s %-18s %-18s %-18s%n",
                "Field", "Freq target", "Freq actual", "Eq target", "Eq actual");
        System.out.println("-".repeat(85));

        for (String field : GeneratorConfig.FIELDS) {
            double[] stats = fieldStats(subs, field);
            double freqTarget = config.getFieldFrequency(field) * 100;
            double eqTarget = config.getEqualityFrequency(field) * 100;

            System.out.printf("%-12s %-18s %-18s %-18s %-18s%n",
                    field,
                    String.format("%.2f%%", freqTarget),
                    String.format("%.2f%%", stats[0]),
                    String.format("%.2f%%", eqTarget),
                    String.format("%.2f%%", stats[1]));
        }
    }

    /** Returns [fieldFreq%, eqFreq%] for a given field across subscriptions. */
    private static double[] fieldStats(List<Subscription> subs, String field) {
        int total = subs.size(), present = 0, eqCount = 0;
        for (Subscription sub : subs) {
            for (Predicate p : sub.predicates()) {
                if (p.field().equals(field)) {
                    present++;
                    if (p.operator() == Operator.EQ) eqCount++;
                }
            }
        }
        return new double[]{
                (present * 100.0) / total,
                present > 0 ? (eqCount * 100.0) / present : 0
        };
    }

    private static void runVerification(GeneratorConfig config) throws Exception {
        System.out.println("=== Frequency Verification (" + VERIFY_RUNS + " runs × "
                + config.getSubscriptions() + " subscriptions) ===\n");

        List<String> fields = GeneratorConfig.FIELDS;
        // [fieldIndex][run] -> {freqActual, eqActual}
        double[][] allFreq = new double[fields.size()][VERIFY_RUNS];
        double[][] allEq = new double[fields.size()][VERIFY_RUNS];

        for (int r = 0; r < VERIFY_RUNS; r++) {
            ParallelGenerator gen = new ParallelGenerator(config.getThreads());
            List<Subscription> subs = gen.generateSubscriptions(config.getSubscriptions(), config);
            for (int f = 0; f < fields.size(); f++) {
                double[] stats = fieldStats(subs, fields.get(f));
                allFreq[f][r] = stats[0];
                allEq[f][r] = stats[1];
            }
            System.out.print("  Run " + (r + 1) + "/" + VERIFY_RUNS + " done\r");
        }

        System.out.printf("\n%-12s %-10s %-28s %-28s%n", "Field", "Target", "Freq actual (min/avg/max)", "Eq actual (min/avg/max)");
        System.out.println("-".repeat(80));

        for (int f = 0; f < fields.size(); f++) {
            String field = fields.get(f);
            double freqTarget = config.getFieldFrequency(field) * 100;
            double eqTarget = config.getEqualityFrequency(field) * 100;

            System.out.printf("%-12s %-10s %-28s %-28s%n",
                    field,
                    String.format("%.0f/%.0f%%", freqTarget, eqTarget),
                    String.format("%.2f / %.2f / %.2f%%", min(allFreq[f]), avg(allFreq[f]), max(allFreq[f])),
                    String.format("%.2f / %.2f / %.2f%%", min(allEq[f]), avg(allEq[f]), max(allEq[f])));
        }
    }

    private static double min(double[] a) { double m = a[0]; for (double v : a) m = Math.min(m, v); return m; }
    private static double max(double[] a) { double m = a[0]; for (double v : a) m = Math.max(m, v); return m; }
    private static double avg(double[] a) { double s = 0; for (double v : a) s += v; return s / a.length; }
}
