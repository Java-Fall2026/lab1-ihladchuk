package ua.store;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.store.model.Customer;
import ua.store.model.Order;
import ua.store.model.OrderItem;
import ua.store.model.OrderStatus;
import ua.store.model.Product;
import ua.store.util.StoreUtils;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoreDomainTest {

    @Test
    @DisplayName("Should create valid domain entities and normalize fields")
    void shouldCreateValidEntities() {
        Customer customer = new Customer("  Ivan@MAIL.com ", "  Ivan  ", " +380501234567 ");
        Product product = Product.of("  prod-101 ", " Laptop ", 25000.0);
        Order order = new Order("ORD-1", customer, LocalDate.now(), OrderStatus.NEW, 50000.0);
        OrderItem item = new OrderItem(order, product, 2, 24000.0);

        assertEquals("ivan@mail.com", customer.email());
        assertEquals("Ivan", customer.name());
        assertEquals("PROD-101", product.getSku());
        assertEquals(OrderStatus.NEW, order.getStatus());
        assertEquals(2, item.getQuantity());
    }

    @Test
    @DisplayName("Should compute lineTotal and priceDifference accurately")
    void shouldComputeOrderItemMetrics() {
        Customer customer = new Customer("user@test.com", "User", "123");
        Product product = Product.of("SKU-1", "Mouse", 1200.0);
        Order order = new Order("ORD-2", customer, LocalDate.now(), OrderStatus.PAID, 3000.0);
        OrderItem item = new OrderItem(order, product, 3, 1000.0);

        assertEquals(3000.0, item.lineTotal(), 1e-6);
        assertEquals(-200.0, item.priceDifference(), 1e-6);
        assertTrue(StoreUtils.priceChangeNote(item).contains("200.00"));
    }

    @Test
    @DisplayName("Should return expected action for order status")
    void shouldReturnActionForStatus() {
        String action = StoreUtils.availableAction(OrderStatus.DELIVERED);
        assertTrue(action.contains("завершено"));
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException on invalid customer or setter values")
    void shouldValidateEntityConstraints() {
        assertThrows(IllegalArgumentException.class,
                () -> new Customer("  ", "Name", "123"));

        Product product = Product.of("SKU-2", "Keyboard", 500.0);
        assertThrows(IllegalArgumentException.class, () -> product.setPrice(-10.0));
        assertEquals(500.0, product.getPrice(), 1e-6);
    }
}
