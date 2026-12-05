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
import ua.store.web.ApiServer;

import java.io.IOException;
import java.nio.file.Path;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.fromResource("app.properties");
        int port = config.getRequiredInt("server.port");
        Path productsPath = config.getRequiredPath("storage.products.file");
        Path ordersPath = config.getRequiredPath("storage.orders.file");
        Path productsExportPath = config.getRequiredPath("storage.products.export.file");
        Path ordersExportPath = config.getRequiredPath("storage.orders.export.file");

        ProductRepository productRepo = new ProductRepository();
        OrderRepository orderRepo = new OrderRepository();
        FileStorage<Product> productStorage = new FileStorage<>(Product.class);
        FileStorage<Order> orderStorage = new FileStorage<>(Order.class);

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            LoadResult productsResult = DataLoader.load(productsPath, productStorage, productRepo, validator);
            LoadResult ordersResult = DataLoader.load(ordersPath, orderStorage, orderRepo, validator);
            System.out.printf("Товари -> прочитано: %d, додано: %d, відкинуто: %d%n",
                    productsResult.totalRead(), productsResult.added(), productsResult.rejectedCount());
            System.out.printf("Замовлення -> прочитано: %d, додано: %d, відкинуто: %d%n",
                    ordersResult.totalRead(), ordersResult.added(), ordersResult.rejectedCount());
        }

        ApiServer server = new ApiServer(port, productRepo, orderRepo);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                server.stop();
                productStorage.save(productsExportPath, productRepo.findAll());
                orderStorage.save(ordersExportPath, orderRepo.findAll());
                log.info("Saved repositories state to {} and {}", productsExportPath, ordersExportPath);
            } catch (Exception e) {
                log.error("Error during server shutdown: {}", e.getMessage(), e);
            }
        }));

        try {
            server.start();
            System.out.println("Сервер запущено: http://localhost:" + server.port());
        } catch (IOException e) {
            log.error("Failed to start server: {}", e.getMessage(), e);
            throw e;
        }
    }
}
