package ua.store;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.store.config.AppConfig;
import ua.store.io.DataLoader;
import ua.store.io.FileStorage;
import ua.store.io.LoadResult;
import ua.store.model.Order;
import ua.store.model.Product;
import ua.store.repository.OrderRepository;
import ua.store.repository.ProductRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        System.out.println("=== 1. Читання конфігурації ===");
        AppConfig config;
        try {
            config = AppConfig.fromResource("app.properties");
        } catch (IOException e) {
            log.error("Cannot load app.properties: {}", e.getMessage(), e);
            System.out.println("Помилка читання конфігурації: " + e.getMessage());
            return;
        }

        Path productsPath = config.getRequiredPath("storage.products.file");
        Path ordersPath = config.getRequiredPath("storage.orders.file");
        Path brokenPath = config.getRequiredPath("storage.broken.file");
        Path exportPath = config.getRequiredPath("storage.export.file");
        System.out.println("Шлях товарів: " + productsPath);
        System.out.println("Шлях замовлень: " + ordersPath);

        ProductRepository productRepo = new ProductRepository();
        OrderRepository orderRepo = new OrderRepository();
        FileStorage<Product> productStorage = new FileStorage<>(Product.class);
        FileStorage<Order> orderStorage = new FileStorage<>(Order.class);

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            System.out.println("\n=== 2. Завантаження товарів (JSON) і замовлень (YAML) ===");
            LoadResult productsResult = DataLoader.load(productsPath, productStorage, productRepo, validator);
            printSummary("Товари", productsResult);

            LoadResult ordersResult = DataLoader.load(ordersPath, orderStorage, orderRepo, validator);
            printSummary("Замовлення", ordersResult);

            System.out.println("\n=== 3. Відкинуті записи ===");
            printRejected("Товари", productsResult);
            printRejected("Замовлення", ordersResult);

            System.out.println("\n=== 4. Спроба завантажити пошкоджений файл ===");
            LoadResult brokenResult = DataLoader.load(brokenPath, productStorage, productRepo, validator);
            printSummary("Пошкоджений файл", brokenResult);
            printRejected("Пошкоджений файл", brokenResult);
        }

        System.out.println("\n=== 5. Зміна репозиторію і збереження в новий файл ===");
        productRepo.removeByIdentity("PROD-102");
        productRepo.addIfAbsent(Product.of("PROD-200", "Станція живлення EcoFlow", 18500.00));
        try {
            productStorage.save(exportPath, productRepo.findAll());
            log.info("Saved {} products to {}", productRepo.size(), exportPath);
            System.out.println("Збережено товарів у " + exportPath + ": " + productRepo.size());

            System.out.println("\n=== 6. Повторне завантаження збереженого файлу ===");
            List<Product> reloaded = productStorage.load(exportPath);
            System.out.println("Повторно завантажено: " + reloaded.size());
            System.out.println("Вміст збігається з репозиторієм: " + reloaded.equals(productRepo.findAll()));
        } catch (IOException e) {
            log.error("Failed to save or reload {}: {}", exportPath, e.getMessage(), e);
            System.out.println("Помилка збереження або повторного читання: " + e.getMessage());
        }
    }

    private static void printSummary(String label, LoadResult result) {
        System.out.printf("%s -> прочитано: %d, додано: %d, відкинуто: %d%n",
                label, result.totalRead(), result.added(), result.rejectedCount());
    }

    private static void printRejected(String label, LoadResult result) {
        System.out.println(label + " (відкинуто " + result.rejectedCount() + "):");
        for (String reason : result.rejected()) {
            System.out.println(" - " + reason);
        }
    }
}
