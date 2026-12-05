package ua.store;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.store.io.ProductLoader;
import ua.store.model.Customer;
import ua.store.model.Order;
import ua.store.model.OrderItem;
import ua.store.model.OrderStatus;
import ua.store.model.Product;
import ua.store.util.StoreUtils;

import java.time.LocalDate;
import java.util.List;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        log.info("Starting online store application");

        System.out.println("=== 1. Читання CSV-файлу з коректними та некоректними рядками ===");
        List<Product> products = ProductLoader.load("data/products.csv");
        System.out.println("Завантажено коректних товарів: " + products.size());
        for (Product product : products) {
            System.out.println(" - " + product);
        }

        System.out.println("\n=== 2. Спроба прочитати відсутній файл ===");
        List<Product> missing = ProductLoader.load("data/missing.csv");
        System.out.println("Програма продовжила роботу, завантажено з відсутнього файлу: " + missing.size());

        System.out.println("\n=== 3. Некоректне значення в сеттері та обробка винятку ===");
        if (!products.isEmpty()) {
            Product first = products.get(0);
            System.out.println("Початкова ціна товару " + first.getSku() + ": " + StoreUtils.formatMoney(first.getPrice()));
            try {
                first.setPrice(-100.0);
            } catch (IllegalArgumentException e) {
                log.warn("Failed to update price for {}: {}", first.getSku(), e.getMessage());
                System.out.println("Оброблено помилку сеттера: " + e.getMessage());
            }
            System.out.println("Ціна після спроби: " + StoreUtils.formatMoney(first.getPrice()));

            Customer customer = new Customer("ivan@mail.com", "Іван", "+380501234567");
            Order order = new Order("ORD-3001", customer, LocalDate.now(), OrderStatus.NEW, first.getPrice());
            OrderItem item = new OrderItem(order, first, 2, first.getPrice());
            System.out.println("Сума позиції: " + StoreUtils.formatMoney(item.lineTotal()));
        }

        System.out.println("\n=== 4. Перевірка трьох рівнів логування ===");
        log.info("Demo INFO level message");
        log.warn("Demo WARN level message");
        log.error("Demo ERROR level message");
    }
}
