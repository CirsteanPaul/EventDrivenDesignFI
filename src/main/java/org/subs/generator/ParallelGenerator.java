package org.subs.generator;

import org.subs.model.Publication;
import org.subs.model.Subscription;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class ParallelGenerator {

    private final int threadCount;

    public ParallelGenerator(int threadCount) {
        this.threadCount = threadCount;
    }

    public List<Publication> generatePublications(int count) throws Exception {
        if (threadCount <= 1) {
            return PublicationGenerator.generate(count);
        }

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        List<Future<List<Publication>>> futures = new ArrayList<>();
        int chunkSize = count / threadCount;

        for (int t = 0; t < threadCount; t++) {
            int from = t * chunkSize;
            int to = (t == threadCount - 1) ? count : from + chunkSize;
            int size = to - from;
            futures.add(executor.submit(() -> PublicationGenerator.generate(size)));
        }

        List<Publication> result = new ArrayList<>(count);
        for (Future<List<Publication>> f : futures) {
            result.addAll(f.get());
        }
        executor.shutdown();
        return result;
    }

    public List<Subscription> generateSubscriptions(int count, GeneratorConfig config) throws Exception {
        // Matrix pre-computation is sequential (fast), then generation is parallel
        SubscriptionGenerator gen = new SubscriptionGenerator(count, config);

        if (threadCount <= 1) {
            return gen.generate(0, count);
        }

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        List<Future<List<Subscription>>> futures = new ArrayList<>();
        int chunkSize = count / threadCount;

        for (int t = 0; t < threadCount; t++) {
            int from = t * chunkSize;
            int to = (t == threadCount - 1) ? count : from + chunkSize;
            futures.add(executor.submit(() -> gen.generate(from, to)));
        }

        List<Subscription> result = new ArrayList<>(count);
        for (Future<List<Subscription>> f : futures) {
            result.addAll(f.get());
        }
        executor.shutdown();
        return result;
    }
}
