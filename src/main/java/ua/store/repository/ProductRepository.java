package ua.store.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.store.model.Product;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class ProductRepository extends GenericRepository<Product> {

    private static final Logger log = LoggerFactory.getLogger(ProductRepository.class);

    public ProductRepository() {
        super(Product.class, Product::getSku);
    }

    public List<Product> sortByPriceAsc() {
        List<Product> result = findAllSorted(
                Comparator.comparingDouble(Product::getPrice).thenComparing(Product::getSku));
        log.info("Sorted {} products by price ascending", result.size());
        return result;
    }

    public List<Product> sortByPriceDescThenTitle() {
        List<Product> result = findAllSorted(
                Comparator.comparingDouble(Product::getPrice)
                        .reversed()
                        .thenComparing(Product::getTitle, Comparator.nullsLast(String::compareToIgnoreCase)));
        log.info("Sorted {} products by price descending then title", result.size());
        return result;
    }

    public List<Product> findByTitleContains(String query) {
        if (query == null || query.isBlank()) {
            log.error("Product search failed: title query must not be blank");
            throw new IllegalArgumentException("Title query must not be blank");
        }
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        List<Product> result = streamAll()
                .filter(p -> p.getTitle().toLowerCase(Locale.ROOT).contains(normalized))
                .sorted(Comparator.comparing(Product::getTitle))
                .toList();
        logSearchResult("title contains '" + normalized + "'", result.size());
        return result;
    }

    public List<Product> findByPriceRange(double minPrice, double maxPrice) {
        if (minPrice < 0 || maxPrice < minPrice) {
            log.error("Invalid price range: {}..{}", minPrice, maxPrice);
            throw new IllegalArgumentException("Invalid price range: " + minPrice + ".." + maxPrice);
        }
        List<Product> result = streamAll()
                .filter(p -> p.getPrice() >= minPrice && p.getPrice() <= maxPrice)
                .sorted(Comparator.comparingDouble(Product::getPrice))
                .toList();
        logSearchResult("price in [" + minPrice + ", " + maxPrice + "]", result.size());
        return result;
    }

    public List<Product> findByTitleAndMaxPrice(String query, double maxPrice, int limit) {
        if (query == null || query.isBlank() || maxPrice <= 0 || limit <= 0) {
            log.error("Invalid parameters for combined product search");
            throw new IllegalArgumentException("Query must not be blank, maxPrice and limit must be > 0");
        }
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        List<Product> result = streamAll()
                .filter(p -> p.getTitle().toLowerCase(Locale.ROOT).contains(normalized) && p.getPrice() <= maxPrice)
                .sorted(Comparator.comparingDouble(Product::getPrice))
                .limit(limit)
                .toList();
        logSearchResult("title contains '" + normalized + "' and price <= " + maxPrice + " (limit " + limit + ")",
                result.size());
        return result;
    }

    public Optional<Product> findFirstCheaperThan(double maxPrice) {
        if (maxPrice <= 0) {
            log.error("Invalid maxPrice for product lookup: {}", maxPrice);
            throw new IllegalArgumentException("Max price must be > 0, got: " + maxPrice);
        }
        Optional<Product> found = streamAll()
                .filter(p -> p.getPrice() < maxPrice)
                .sorted(Comparator.comparingDouble(Product::getPrice))
                .findFirst();
        if (found.isPresent()) {
            log.info("Found product cheaper than {}: {}", maxPrice, found.get().getSku());
        } else {
            log.warn("No product found cheaper than {}", maxPrice);
        }
        return found;
    }

    public double totalCatalogPrice() {
        double sum = streamAll()
                .mapToDouble(Product::getPrice)
                .sum();
        log.info("Computed total catalog price across {} products: {}", size(), sum);
        return sum;
    }

    private void logSearchResult(String criterion, int count) {
        if (count == 0) {
            log.warn("No products found for {}", criterion);
        } else {
            log.info("Found {} products for {}", count, criterion);
        }
    }
}
