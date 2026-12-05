package ua.store.io;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.store.exception.InvalidDataException;
import ua.store.model.Product;
import ua.store.util.StoreUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ProductLoader {

    private static final Logger log = LoggerFactory.getLogger(ProductLoader.class);

    private ProductLoader() {
    }

    public static Product parseLine(String line, int lineNumber) throws InvalidDataException {
        if (line == null || line.isBlank()) {
            throw new InvalidDataException("Line " + lineNumber + ": empty row");
        }
        String[] parts = line.split(",", -1);
        if (parts.length != 3) {
            throw new InvalidDataException(
                    "Line " + lineNumber + ": expected 3 columns, got " + parts.length);
        }
        try {
            String sku = StoreUtils.normalizeSku(parts[0]);
            String title = StoreUtils.requireNotBlank(parts[1], "Product title");
            double price = StoreUtils.requirePositive(Double.parseDouble(parts[2].trim()), "Product price");
            return Product.of(sku, title, price);
        } catch (IllegalArgumentException e) {
            throw new InvalidDataException(
                    "Line " + lineNumber + ": invalid product data - " + e.getMessage(), e);
        }
    }

    public static List<Product> load(Path path) {
        if (path == null) {
            log.error("CSV path must not be null");
            return List.of();
        }
        return load(path.toString());
    }

    public static List<Product> load(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            log.error("CSV file path must not be blank");
            return List.of();
        }
        List<Product> products = new ArrayList<>();
        int skipped = 0;
        try (BufferedReader reader = Files.newBufferedReader(Path.of(filePath), StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null) {
                log.warn("CSV file {} is empty", filePath);
                return products;
            }
            int lineNumber = 1;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                try {
                    products.add(parseLine(line, lineNumber));
                } catch (InvalidDataException e) {
                    skipped++;
                    log.warn("Skipping invalid row: {}", e.getMessage());
                }
            }
            log.info("Loaded {} products from {}", products.size(), filePath);
        } catch (NoSuchFileException e) {
            log.error("CSV file not found: {}", filePath, e);
        } catch (InvalidPathException | IOException | SecurityException e) {
            log.error("Failed to read CSV file: {}", filePath, e);
        } finally {
            log.info("Finished processing {} (loaded={}, skipped={})", filePath, products.size(), skipped);
        }
        return products;
    }
}
