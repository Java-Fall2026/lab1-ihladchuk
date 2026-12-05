package ua.store;

import ua.store.exception.DuplicateIdentityException;
import ua.store.io.ProductLoader;
import ua.store.model.Customer;
import ua.store.model.Order;
import ua.store.model.OrderStatus;
import ua.store.model.Product;
import ua.store.repository.GenericRepository;

import java.time.LocalDate;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        System.out.println("=== 1. Три репозиторії різних типів і пошук за identity ===");
        GenericRepository<Customer> customerRepo = new GenericRepository<>(Customer.class, c -> c.email());
        GenericRepository<Product> productRepo = new GenericRepository<>(Product.class, p -> p.getSku());
        GenericRepository<Order> orderRepo = new GenericRepository<>(Order.class, o -> o.getOrderId());

        Customer ivan = new Customer("Ivan@MAIL.com", "Іван Гладчук", "+380501234567");
        customerRepo.add(ivan);
        Order order1 = new Order("ORD-1001", ivan, LocalDate.now(), OrderStatus.NEW, 32999.99);
        orderRepo.add(order1);

        System.out.println("Пошук клієнта (знайдено): " + customerRepo.findByIdentity("ivan@mail.com"));
        System.out.println("Пошук замовлення (не знайдено): " + orderRepo.findByIdentity("ORD-9999"));

        System.out.println("\n=== 2. Наповнення репозиторію товарів із CSV-файла ===");
        List<Product> loadedProducts = ProductLoader.load("data/products.csv");
        for (Product product : loadedProducts) {
            try {
                productRepo.add(product);
            } catch (DuplicateIdentityException e) {
                System.out.println("Дублікат із CSV перехоплено: " + e.getMessage());
            }
        }
        System.out.println("Усього унікальних товарів у репозиторії: " + productRepo.size());
        System.out.println("Пошук товару PROD-102: " + productRepo.findByIdentity("PROD-102"));
        System.out.println("Пошук товару PROD-999: " + productRepo.findByIdentity("PROD-999"));

        System.out.println("\n=== 3. Дублікат через add і через addIfAbsent ===");
        Product duplicate = Product.of("PROD-102", "Мишка копія", 999.0);
        try {
            productRepo.add(duplicate);
        } catch (DuplicateIdentityException e) {
            System.out.println("add() кинув виняток: " + e.getMessage());
        }
        boolean added = productRepo.addIfAbsent(duplicate);
        System.out.println("addIfAbsent() повернув: " + added + ", розмір: " + productRepo.size());

        System.out.println("\n=== 4. Видалення наявного й відсутнього елемента ===");
        System.out.println("Видалення PROD-106: " + productRepo.removeByIdentity("PROD-106"));
        System.out.println("Видалення PROD-000: " + productRepo.removeByIdentity("PROD-000"));

        System.out.println("\n=== 5. Демонстрація ERROR при передачі null ===");
        try {
            customerRepo.add(null);
        } catch (IllegalArgumentException e) {
            System.out.println("Перехоплено виняток: " + e.getMessage());
        }

        System.out.println("\nПоточний список товарів (" + productRepo.size() + "):");
        for (Product p : productRepo.findAll()) {
            System.out.println(" - " + p);
        }
    }
}
