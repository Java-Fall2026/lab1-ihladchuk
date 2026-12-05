package ua.store;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.store.exception.InvalidDataException;
import ua.store.io.ProductLoader;
import ua.store.model.Product;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductLoaderTest {

    @Test
    @DisplayName("Should parse valid CSV line into Product")
    void shouldParseValidLine() throws InvalidDataException {
        Product product = ProductLoader.parseLine("prod-10,Monitor,9500.5", 2);

        assertEquals("PROD-10", product.getSku());
        assertEquals("Monitor", product.getTitle());
        assertEquals(9500.5, product.getPrice(), 1e-6);
    }

    @Test
    @DisplayName("Should throw InvalidDataException with line number when column count is invalid")
    void shouldThrowOnWrongColumnCount() {
        InvalidDataException ex = assertThrows(
                InvalidDataException.class,
                () -> ProductLoader.parseLine("PROD-11,Mouse", 4));

        assertTrue(ex.getMessage().contains("4"));
    }

    @Test
    @DisplayName("Should throw InvalidDataException with cause on invalid price format or value")
    void shouldThrowWithCauseOnInvalidPrice() {
        InvalidDataException formatEx = assertThrows(
                InvalidDataException.class,
                () -> ProductLoader.parseLine("PROD-12,Cable,not_a_number", 5));
        assertTrue(formatEx.getMessage().contains("5"));
        assertInstanceOf(NumberFormatException.class, formatEx.getCause());

        InvalidDataException domainEx = assertThrows(
                InvalidDataException.class,
                () -> ProductLoader.parseLine("PROD-13,Cable,-15.0", 6));
        assertTrue(domainEx.getMessage().contains("6"));
        assertInstanceOf(IllegalArgumentException.class, domainEx.getCause());
    }

    @Test
    @DisplayName("Should load valid rows and skip invalid rows from temporary CSV file")
    void shouldLoadAndSkipInvalidRows(@TempDir Path tempDir) throws IOException {
        Path csv = tempDir.resolve("test-products.csv");
        Files.writeString(csv, String.join("\n",
                "sku,title,price",
                "PROD-1,Phone,15000.0",
                "PROD-2,Broken",
                "PROD-3,BadPrice,xyz",
                "PROD-4,Charger,750.0"), StandardCharsets.UTF_8);

        List<Product> products = ProductLoader.load(csv);

        assertEquals(2, products.size());
        assertEquals("PROD-1", products.get(0).getSku());
        assertEquals("PROD-4", products.get(1).getSku());
    }

    @Test
    @DisplayName("Should return empty list when CSV file does not exist")
    void shouldHandleMissingFile(@TempDir Path tempDir) {
        Path missing = tempDir.resolve("does-not-exist.csv");

        List<Product> products = ProductLoader.load(missing);

        assertTrue(products.isEmpty());
    }
}
