package ua.store;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.store.exception.DuplicateIdentityException;
import ua.store.io.ProductLoader;
import ua.store.model.Customer;
import ua.store.model.Order;
import ua.store.model.OrderStatus;
import ua.store.model.Product;
import ua.store.repository.OrderRepository;
import ua.store.repository.ProductRepository;
import ua.store.repository.SortOrder;
import ua.store.util.StoreUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        System.out.println("=== 1. Наповнення доменних репозиторіїв ===");
        ProductRepository productRepo = new ProductRepository();
        for (Product product : ProductLoader.load("data/products.csv")) {
            try {
                productRepo.add(product);
            } catch (DuplicateIdentityException ignored) {
            }
        }
        productRepo.addIfAbsent(Product.of("PROD-107", "Клавіатура Keychron", 3200.00));
        productRepo.addIfAbsent(Product.of("PROD-108", "Мишка ігрова", 1250.50));

        Customer ivan = new Customer("ivan@mail.com", "Іван Гладчук", "+380501234567");
        Customer olena = new Customer("olena@mail.com", "Олена Коваль", "+380631234567");

        OrderRepository orderRepo = new OrderRepository();
        LocalDate today = LocalDate.now();
        orderRepo.add(new Order("ORD-1002", olena, today.minusDays(2), OrderStatus.PAID, 4500.00));
        orderRepo.add(new Order("ORD-1001", ivan, today.minusDays(1), OrderStatus.NEW, 32999.99));
        orderRepo.add(new Order("ORD-1003", ivan, today, OrderStatus.PAID, 1890.00));
        orderRepo.add(new Order("ORD-1004", olena, today, OrderStatus.DELIVERED, 1250.50));

        System.out.println("\n=== 2. Природне і доменне сортування ===");
        List<Product> naturalProducts = new ArrayList<>(productRepo.findAll());
        Collections.sort(naturalProducts);
        System.out.println("Природний порядок Product (SKU): " + naturalProducts.stream().map(Product::getSku).toList());
        System.out.println("За ціною зростанням: " + productRepo.sortByPriceAsc());
        System.out.println("Багаторівневе (ціна спаданням, назва): " + productRepo.sortByPriceDescThenTitle());
        System.out.println("Замовлення (сума спаданням, дата): " + orderRepo.sortByTotalAmountDescThenDate());

        System.out.println("\n=== 3. Сортування за identity (ASC і DESC) ===");
        System.out.println("ASC: " + productRepo.findAllSortedByIdentity(SortOrder.ASC).stream().map(Product::getSku).toList());
        System.out.println("DESC: " + productRepo.findAllSortedByIdentity(SortOrder.DESC).stream().map(Product::getSku).toList());

        System.out.println("\n=== 4. TreeSet із компаратором по ціні ===");
        Set<Product> byPrice = new TreeSet<>(Comparator.comparingDouble(Product::getPrice));
        byPrice.add(Product.of("PROD-A", "Товар A", 1250.50));
        byPrice.add(Product.of("PROD-B", "Товар B", 1250.50));
        System.out.println("Додано 2 різних товари з ціною 1250.50, розмір TreeSet: " + byPrice.size());

        System.out.println("\n=== 5. Пошук через Stream API ===");
        System.out.println("Назва містить 'мишка': " + productRepo.findByTitleContains("мишка"));
        System.out.println("Ціна 1000..4000: " + productRepo.findByPriceRange(1000.0, 4000.0));
        System.out.println("Назва 'мишка' і ціна <= 2000 (limit 1): " + productRepo.findByTitleAndMaxPrice("мишка", 2000.0, 1));
        System.out.println("Замовлення ivan@mail.com: " + orderRepo.findByCustomerEmail("ivan@mail.com"));
        System.out.println("Замовлення за останні 2 дні: " + orderRepo.findByDateRange(today.minusDays(1), today));
        System.out.println("Оплачені від 2000: " + orderRepo.findByStatusAndMinAmount(OrderStatus.PAID, 2000.0));
        System.out.println("Унікальні email клієнтів: " + orderRepo.findDistinctCustomerEmails());

        System.out.println("\n=== 6. Optional без isPresent() + get() ===");
        String cheapTitle = productRepo.findFirstCheaperThan(100.0)
                .map(Product::getTitle)
                .orElse("Немає товарів дешевше 100.00");
        System.out.println("Найдешевший до 100 грн: " + cheapTitle);
        String missingOrderId = orderRepo.findFirstByStatus(OrderStatus.CANCELLED)
                .map(Order::getOrderId)
                .orElseGet(() -> "Скасованих замовлень немає");
        System.out.println("Перше скасоване замовлення: " + missingOrderId);
        orderRepo.findFirstByStatus(OrderStatus.PAID)
                .ifPresent(o -> System.out.println("Знайдене оплачене замовлення: " + o.getOrderId()));

        System.out.println("\n=== 7. Групування та агрегація ===");
        System.out.println("Групи замовлень: " + orderRepo.groupByStatus());
        System.out.println("Кількість за статусами: " + orderRepo.countByStatus());
        System.out.println("Загальна вартість каталогу: " + StoreUtils.formatMoney(productRepo.totalCatalogPrice()));
        System.out.println("Сумарна виручка замовлень: " + StoreUtils.formatMoney(orderRepo.totalRevenue()));

        System.out.println("\n=== 8. Одноразовість стріму ===");
        Stream<Product> stream = productRepo.streamAll();
        System.out.println("Перше споживання стріму (count): " + stream.count());
        try {
            stream.forEach(p -> System.out.println(p.getSku()));
        } catch (IllegalStateException e) {
            log.error("Attempted to reuse consumed stream: {}", e.getMessage(), e);
            System.out.println("Помилка повторного використання стріму: " + e.getMessage());
        }
    }
}
