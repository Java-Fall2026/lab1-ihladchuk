package ua.store;

import ua.store.model.Customer;
import ua.store.model.Order;
import ua.store.model.OrderItem;
import ua.store.model.Product;
import ua.store.util.StoreUtils;

import java.time.LocalDate;

public class Main {

    public static void main(String[] args) {
        System.out.println("=== Створення об'єктів ===");
        Customer customer = Customer.of("  Ivan@MAIL.com ", "  Іван Гладчук  ", " +380501234567 ");
        Product laptop = Product.of("  prod-1092 ", "  Ноутбук ThinkPad  ", 32999.99);
        Order order = new Order("ORD-1001", customer, LocalDate.now(), "  new ", 65999.98);
        OrderItem item = new OrderItem(order, laptop, 2, 31500.00);
        System.out.println("Об'єкти створено успішно.");

        System.out.println("\n=== Нормалізація ===");
        System.out.println("Email: \"  Ivan@MAIL.com \" -> " + customer.getEmail());
        System.out.println("SKU: \"  prod-1092 \" -> " + laptop.getSku());
        System.out.println("Статус: \"  new \" -> " + order.getStatus());
        System.out.println("Capitalize: \"  dELIVERED \" -> " + StoreUtils.capitalize("  dELIVERED "));

        System.out.println("\n=== Невалідні значення ===");
        try {
            Customer.of("   ", "Марія", "+380671112233");
        } catch (IllegalArgumentException e) {
            System.out.println("Помилка 1: " + e.getMessage());
        }

        try {
            new Order("ORD-1002", customer, LocalDate.now().plusDays(3), "NEW", 100.0);
        } catch (IllegalArgumentException e) {
            System.out.println("Помилка 2: " + e.getMessage());
        }

        try {
            new OrderItem(order, laptop, 1500, 31500.0);
        } catch (IllegalArgumentException e) {
            System.out.println("Помилка 3: " + e.getMessage());
        }

        System.out.println("\n=== Спроба зіпсувати через сеттер ===");
        System.out.println("Ціна до: " + StoreUtils.formatMoney(laptop.getPrice()));
        try {
            laptop.setPrice(-150.0);
        } catch (IllegalArgumentException e) {
            System.out.println("Відхилено: " + e.getMessage());
        }
        System.out.println("Ціна після: " + StoreUtils.formatMoney(laptop.getPrice()));

        try {
            order.setStatus("UNKNOWN");
        } catch (IllegalArgumentException e) {
            System.out.println("Відхилено: " + e.getMessage());
        }
        System.out.println("Статус після: " + order.getStatus());

        System.out.println("\n=== equals та hashCode ===");
        Customer sameCustomer = Customer.of("ivan@mail.com", "Інше Ім'я", "+380990000000");
        Customer otherCustomer = Customer.of("olena@mail.com", "Олена Коваль", "+380631234567");
        System.out.println("== : " + (customer == sameCustomer));
        System.out.println("equals (однакові): " + customer.equals(sameCustomer));
        System.out.println("hashCode рівні: " + (customer.hashCode() == sameCustomer.hashCode()));
        System.out.println("equals (різні): " + customer.equals(otherCustomer));

        System.out.println("\n=== Обчислювані методи ===");
        System.out.println("lineTotal: " + StoreUtils.formatMoney(item.lineTotal()));
        System.out.println("priceDifference (до зміни ціни): " + StoreUtils.formatMoney(item.priceDifference()));
        laptop.setPrice(30000.00);
        System.out.println("priceDifference (після зміни ціни): " + StoreUtils.formatMoney(StoreUtils.priceDifference(item)));

        System.out.println("\n=== toString() ===");
        System.out.println(customer);
        System.out.println(laptop);
        System.out.println(order);
        System.out.println(item);

        // ValidationHelper.requirePositive(10.0, "Price"); // Does not compile: ValidationHelper is package-private in ua.store.util
    }
}
