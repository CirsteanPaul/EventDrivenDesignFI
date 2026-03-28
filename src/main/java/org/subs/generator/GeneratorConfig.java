package org.subs.generator;

import org.subs.model.Operator;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public class GeneratorConfig {

    public static final List<String> COMPANIES = List.of(
            "Google", "Amazon", "Meta", "Apple", "Microsoft",
            "Netflix", "Tesla", "Nvidia", "Intel", "IBM"
    );
    public static final List<String> DATES = List.of(
            "1.01.2022", "2.02.2022", "3.03.2022", "4.04.2022",
            "5.05.2022", "6.06.2022", "7.07.2022", "8.08.2022",
            "9.09.2022", "10.10.2022", "11.11.2022", "12.12.2022"
    );

    public static final double VALUE_MIN = 0, VALUE_MAX = 200;
    public static final double DROP_MIN = 0, DROP_MAX = 100;
    public static final double VARIATION_MIN = 0, VARIATION_MAX = 1;

    public static final List<String> FIELDS = List.of("company", "value", "drop", "variation", "date");

    private final Map<String, Double> fieldFrequencies;
    private final Map<String, Double> equalityFrequencies;
    private final int publications;
    private final int subscriptions;
    private final int threads;
    private final String pubFile;
    private final String subFile;

    public GeneratorConfig(Map<String, Double> fieldFrequencies, Map<String, Double> equalityFrequencies,
                           int publications, int subscriptions, int threads,
                           String pubFile, String subFile) {
        this.fieldFrequencies = fieldFrequencies;
        this.equalityFrequencies = equalityFrequencies;
        this.publications = publications;
        this.subscriptions = subscriptions;
        this.threads = threads;
        this.pubFile = pubFile;
        this.subFile = subFile;
    }

    public static GeneratorConfig defaultConfig() {
        return new GeneratorConfig(
                Map.of("company", 0.9, "value", 0.7, "drop", 0.5, "variation", 0.4, "date", 0.3),
                Map.of("company", 0.7, "value", 0.3, "drop", 0.3, "variation", 0.3, "date", 0.5),
                10_000, 10_000, 1, "publications.txt", "subscriptions.txt"
        );
    }

    public static GeneratorConfig fromFile(String path) throws IOException {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(path)) {
            props.load(fis);
        }

        Map<String, Double> fieldFreq = new HashMap<>();
        Map<String, Double> eqFreq = new HashMap<>();
        for (String field : FIELDS) {
            fieldFreq.put(field, Double.parseDouble(props.getProperty("freq." + field, "0.5")));
            eqFreq.put(field, Double.parseDouble(props.getProperty("eq." + field, "0.5")));
        }

        return new GeneratorConfig(
                fieldFreq, eqFreq,
                Integer.parseInt(props.getProperty("publications", "10000")),
                Integer.parseInt(props.getProperty("subscriptions", "10000")),
                Integer.parseInt(props.getProperty("threads", "1")),
                props.getProperty("publications.file", "publications.txt"),
                props.getProperty("subscriptions.file", "subscriptions.txt")
        );
    }

    public double getFieldFrequency(String field) { return fieldFrequencies.getOrDefault(field, 0.5); }
    public double getEqualityFrequency(String field) { return equalityFrequencies.getOrDefault(field, 0.5); }
    public int getPublications() { return publications; }
    public int getSubscriptions() { return subscriptions; }
    public int getThreads() { return threads; }
    public String getPubFile() { return pubFile; }
    public String getSubFile() { return subFile; }

    public static boolean isStringField(String field) {
        return "company".equals(field) || "date".equals(field);
    }

    public static Operator[] getNonEqualityOperators(String field) {
        if (isStringField(field)) {
            return new Operator[]{Operator.NEQ};
        }
        return new Operator[]{
                Operator.NEQ, Operator.GT,
                Operator.LT, Operator.GTE, Operator.LTE
        };
    }
}
