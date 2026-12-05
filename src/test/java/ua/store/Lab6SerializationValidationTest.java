package ua.store;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ua.store.config.AppConfig;
import ua.store.io.DataLoader;
import ua.store.io.FileStorage;
import ua.store.io.LoadResult;
import ua.store.model.Customer;
import ua.store.model.Order;
import ua.store.model.OrderStatus;
import ua.store.model.Product;
import ua.store.repository.OrderRepository;
import ua.store.repository.ProductRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Lab6SerializationValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    @Test
    @DisplayName("Should save and load equal Product list in JSON format")
    void shouldRoundTripJson(@TempDir Path tempDir) throws IOException {
        FileStorage<Product> storage = new FileStorage<>(Product.class);
        Path file = tempDir.resolve("products.json");
        List<Product> original = List.of(
                Product.of("PROD-101", "Laptop", 32999.99),
                Product.of("PROD-102", "Mouse", 1250.50));

        storage.save(file, original);
        List<Product> loaded = storage.load(file);

        assertEquals(original, loaded);
        assertEquals(original.get(0).getPrice(), loaded.get(0).getPrice(), 1e-6);
    }

    @Test
    @DisplayName("Should save and load equal Order list in YAML format")
    void shouldRoundTripYaml(@TempDir Path tempDir) throws IOException {
        FileStorage<Order> storage = new FileStorage<>(Order.class);
        Path file = tempDir.resolve("orders.yaml");
        Customer customer = new Customer("ivan@mail.com", "Ivan", "+380501234567");
        List<Order> original = List.of(
                new Order("ORD-1001", customer, LocalDate.of(2026, 11, 2), OrderStatus.PAID, 32999.99));

        storage.save(file, original);
        List<Order> loaded = storage.load(file);

        assertEquals(original, loaded);
        assertEquals(LocalDate.of(2026, 11, 2), loaded.get(0).getOrderDate());
    }

    @Test
    @DisplayName("Should serialize LocalDate as ISO string instead of numeric array")
    void shouldWriteIsoDateString(@TempDir Path tempDir) throws IOException {
        FileStorage<Order> storage = new FileStorage<>(Order.class);
        Path file = tempDir.resolve("orders.json");
        Customer customer = new Customer("ivan@mail.com", "Ivan", "+380501234567");
        Order order = new Order("ORD-1001", customer, LocalDate.of(2026, 11, 2), OrderStatus.PAID, 500.0);

        storage.save(file, List.of(order));
        String content = Files.readString(file, StandardCharsets.UTF_8);

        assertTrue(content.contains("2026-11-02"));
        assertFalse(content.contains("[2026"));
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException for unsupported file extension")
    void shouldRejectUnsupportedExtension(@TempDir Path tempDir) {
        FileStorage<Product> storage = new FileStorage<>(Product.class);
        Path badFile = tempDir.resolve("products.txt");

        assertThrows(IllegalArgumentException.class, () -> storage.load(badFile));
        assertThrows(IllegalArgumentException.class, () -> storage.save(badFile, List.of()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidAnnotationCases")
    @DisplayName("Should detect standard Jakarta Validation violations with expected field")
    void shouldCatchStandardAnnotationViolations(String caseName, Object invalidBean, String expectedField) {
        Set<ConstraintViolation<Object>> violations = validator.validate(invalidBean);

        assertFalse(violations.isEmpty(), "Expected violation for " + caseName);
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals(expectedField)));
    }

    private static Stream<Arguments> invalidAnnotationCases() {
        Customer validCustomer = new Customer("ivan@mail.com", "Ivan", "+380501234567");
        LocalDate validDate = LocalDate.of(2026, 11, 2);
        return Stream.of(
                Arguments.of("NotBlank/Pattern sku", Product.of("  ", "Mouse", 500.0), "sku"),
                Arguments.of("Pattern sku", Product.of("BAD-1", "Mouse", 500.0), "sku"),
                Arguments.of("Size title", Product.of("PROD-101", "A", 500.0), "title"),
                Arguments.of("Positive price", Product.of("PROD-101", "Mouse", -10.0), "price"),
                Arguments.of("Email customer", new Customer("not-email", "Ivan", "+380501234567"), "email"),
                Arguments.of("Pattern phone", new Customer("ivan@mail.com", "Ivan", "123"), "phone"),
                Arguments.of("NotNull customer", new Order("ORD-1001", null, validDate, OrderStatus.NEW, 100.0), "customer"),
                Arguments.of("PastOrPresent orderDate", new Order("ORD-1001", validCustomer, LocalDate.now().plusDays(10), OrderStatus.NEW, 100.0), "orderDate"),
                Arguments.of("NotNull status", new Order("ORD-1001", validCustomer, validDate, null, 100.0), "status"),
                Arguments.of("PositiveOrZero totalAmount", new Order("ORD-1001", validCustomer, validDate, OrderStatus.NEW, -5.0), "totalAmount")
        );
    }

    @Test
    @DisplayName("Should enforce custom ValidOrderState constraint across status and totalAmount")
    void shouldValidateCustomOrderStateAnnotation() {
        Customer customer = new Customer("ivan@mail.com", "Ivan", "+380501234567");
        LocalDate date = LocalDate.of(2026, 11, 2);

        Order validPaid = new Order("ORD-1001", customer, date, OrderStatus.PAID, 100.0);
        Order validNewZero = new Order("ORD-1002", customer, date, OrderStatus.NEW, 0.0);
        Order invalidPaidZero = new Order("ORD-1003", customer, date, OrderStatus.PAID, 0.0);

        assertTrue(validator.validate(validPaid).isEmpty());
        assertTrue(validator.validate(validNewZero).isEmpty());
        assertFalse(validator.validate(invalidPaidZero).isEmpty());
    }

    @Test
    @DisplayName("Should load valid entries and record all validation rejections in LoadResult")
    void shouldLoadValidAndRejectInvalidRecords(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("mixed.json");
        Files.writeString(file, """
                [
                  { "sku": "PROD-101", "title": "Mouse", "price": 500.0 },
                  { "sku": "BAD", "title": "A", "price": -5.0 },
                  { "sku": "PROD-102", "title": "Keyboard", "price": 1500.0 }
                ]
                """, StandardCharsets.UTF_8);

        ProductRepository repo = new ProductRepository();
        LoadResult result = DataLoader.load(file, new FileStorage<>(Product.class), repo, validator);

        assertEquals(3, result.totalRead());
        assertEquals(2, result.added());
        assertEquals(1, result.rejectedCount());
        assertEquals(2, repo.size());
        assertTrue(result.rejected().get(0).contains("sku"));
        assertTrue(result.rejected().get(0).contains("title"));
        assertTrue(result.rejected().get(0).contains("price"));
    }

    @Test
    @DisplayName("Should capture duplicate identity in rejected list without throwing")
    void shouldRejectDuplicatesIntoLoadResult(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("duplicates.json");
        Files.writeString(file, """
                [
                  { "sku": "PROD-101", "title": "Mouse", "price": 500.0 },
                  { "sku": "PROD-101", "title": "Mouse Duplicate", "price": 600.0 }
                ]
                """, StandardCharsets.UTF_8);

        ProductRepository repo = new ProductRepository();
        LoadResult result = DataLoader.load(file, new FileStorage<>(Product.class), repo, validator);

        assertEquals(2, result.totalRead());
        assertEquals(1, result.added());
        assertEquals(1, result.rejectedCount());
        assertEquals(1, repo.size());
    }

    @Test
    @DisplayName("Should not crash when file is syntactically broken or missing")
    void shouldHandleBrokenAndMissingFilesGracefully(@TempDir Path tempDir) throws IOException {
        Path broken = tempDir.resolve("broken.json");
        Files.writeString(broken, "{ \"sku\": \"PROD-1\"", StandardCharsets.UTF_8);
        Path missing = tempDir.resolve("missing.json");

        ProductRepository repo = new ProductRepository();
        FileStorage<Product> storage = new FileStorage<>(Product.class);

        LoadResult brokenResult = DataLoader.load(broken, storage, repo, validator);
        LoadResult missingResult = DataLoader.load(missing, storage, repo, validator);

        assertEquals(0, brokenResult.added());
        assertEquals(1, brokenResult.rejectedCount());
        assertEquals(0, missingResult.added());
        assertEquals(1, missingResult.rejectedCount());
    }

    @Test
    @DisplayName("Should throw exception containing key name when property is missing")
    void shouldThrowWithKeyNameWhenPropertyMissing() {
        AppConfig config = new AppConfig(new Properties());

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> config.getRequiredProperty("storage.orders.file"));

        assertTrue(ex.getMessage().contains("storage.orders.file"));
    }
}
