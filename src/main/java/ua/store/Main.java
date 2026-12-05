package ua.store;

import ua.store.model.Customer;
import ua.store.model.Order;
import ua.store.model.OrderItem;
import ua.store.model.OrderStatus;
import ua.store.model.Product;
import ua.store.util.StoreUtils;

import java.time.LocalDate;

public class Main {

    public static void main(String[] args) {
        System.out.println("=== 1. Record Customer та його компоненти ===");
        Customer customer = new Customer("  Ivan@MAIL.com ", "  Іван Гладчук  ", " +380501234567 ");
        System.out.println("email: " + customer.email());
        System.out.println("name: " + customer.name());
        System.out.println("phone: " + customer.phone());

        System.out.println("\n=== 2. Enum OrderStatus ===");
        for (OrderStatus status : OrderStatus.values()) {
            System.out.println(status + " -> " + status.getDescription());
        }
        try {
            OrderStatus.valueOf("UNKNOWN");
        } catch (IllegalArgumentException e) {
            System.out.println("valueOf(\"UNKNOWN\") помилка: " + e.getMessage());
        }

        System.out.println("\n=== 3. Switch-вирази в StoreUtils ===");
        Product laptop = Product.of("  prod-1092 ", "Ноутбук ThinkPad", 32999.99);
        Order order = new Order("ORD-1001", customer, LocalDate.now(), OrderStatus.PAID, 63000.00);
        OrderItem item = new OrderItem(order, laptop, 2, 31500.00);

        System.out.println("Дія для статусу " + order.getStatus() + ": " + StoreUtils.availableAction(order.getStatus()));
        System.out.println("Статус ціни (до зміни): " + StoreUtils.priceChangeNote(item));
        laptop.setPrice(30000.00);
        System.out.println("Статус ціни (після зниження): " + StoreUtils.priceChangeNote(item));

        System.out.println("\n=== 4. Невалідний record у компактному конструкторі ===");
        try {
            new Customer("   ", "Марія", "+380671112233");
        } catch (IllegalArgumentException e) {
            System.out.println("Помилка створення Customer: " + e.getMessage());
        }

        System.out.println("\n=== 5. equals і hashCode для record ===");
        Customer sameCustomer = new Customer("ivan@mail.com", "Іван Гладчук", "+380501234567");
        System.out.println("equals: " + customer.equals(sameCustomer));
        System.out.println("hashCode рівні: " + (customer.hashCode() == sameCustomer.hashCode()));

        System.out.println("\n=== 6. Згенерований toString() для record та інших сутностей ===");
        System.out.println(customer);
        System.out.println(laptop);
        System.out.println(order);
        System.out.println(item);
    }
}
