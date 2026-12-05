package ua.store.repository;

import ua.store.model.Product;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class SearchBenchmark {

    private static final int ITEM_COUNT = 100_000;
    private static final int RUNS = 9;

    public static void main(String[] args) {
        IdentityExtractor<Product> extractor = Product::getSku;
        GenericRepository<Product> repo = new GenericRepository<>(Product.class, extractor);
        for (int i = 0; i < ITEM_COUNT; i++) {
            repo.add(Product.of("PROD-" + i, "Product " + i, 100.0 + i));
        }

        List<Product> list = repo.findAll();

        String firstId = "PROD-0";
        String lastId = "PROD-" + (ITEM_COUNT - 1);
        String missingId = "PROD-MISSING";

        long sink = 0;
        sink += warmup(() -> repo.findByIdentity(firstId), 10_000);
        sink += warmup(() -> linearSearch(list, firstId, extractor), 10_000);
        sink += warmup(() -> repo.findByIdentity(lastId), 1_000);
        sink += warmup(() -> linearSearch(list, lastId, extractor), 20);

        long mapFirst = medianNsPerOp(() -> repo.findByIdentity(firstId), 50_000);
        long listFirst = medianNsPerOp(() -> linearSearch(list, firstId, extractor), 50_000);

        long mapLast = medianNsPerOp(() -> repo.findByIdentity(lastId), 50_000);
        long listLast = medianNsPerOp(() -> linearSearch(list, lastId, extractor), 50);

        long mapMissing = medianNsPerOp(() -> repo.findByIdentity(missingId), 50_000);
        long listMissing = medianNsPerOp(() -> linearSearch(list, missingId, extractor), 50);

        System.out.println("Benchmark completed (warmup sink=" + sink + ")");
        System.out.println("| Сценарій | Map (нс) | List (нс) |");
        System.out.println("|---|---:|---:|");
        System.out.printf("| Перший елемент (%s) | %d | %d |%n", firstId, mapFirst, listFirst);
        System.out.printf("| Останній елемент (%s) | %d | %d |%n", lastId, mapLast, listLast);
        System.out.printf("| Відсутній елемент (%s) | %d | %d |%n", missingId, mapMissing, listMissing);
    }

    private static <E> Optional<E> linearSearch(
            List<E> items, String identity, IdentityExtractor<E> extractor) {
        for (E item : items) {
            if (identity.equals(extractor.identityOf(item))) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }

    private static <E> long warmup(Supplier<Optional<E>> action, int iterations) {
        long count = 0;
        for (int i = 0; i < iterations; i++) {
            if (action.get().isPresent()) {
                count++;
            }
        }
        return count;
    }

    private static <E> long medianNsPerOp(Supplier<Optional<E>> action, int iterations) {
        long[] samples = new long[RUNS];
        for (int r = 0; r < RUNS; r++) {
            long start = System.nanoTime();
            int hits = 0;
            for (int i = 0; i < iterations; i++) {
                if (action.get().isPresent()) {
                    hits++;
                }
            }
            long elapsed = System.nanoTime() - start;
            if (hits < 0) {
                throw new IllegalStateException();
            }
            samples[r] = Math.max(1L, elapsed / iterations);
        }
        Arrays.sort(samples);
        return samples[RUNS / 2];
    }
}
