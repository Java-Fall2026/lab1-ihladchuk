package ua.store;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoreDomainTest {

    @Test
    @DisplayName("Should create valid domain entities and normalize fields")
    void shouldCreateValidEntities() {
        Customer customer = new Customer("  Ivan@MAIL.com ", "  Ivan  ", " +380501234567 ");
        Product product = Product.of("  prod-101 ", " Laptop ", 25000.0);
        Order order = new Order("ORD-1001", customer, LocalDate.now(), OrderStatus.NEW, 50000.0);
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
        Customer customer = new Customer("user@test.com", "User", "+380501234567");
        Product product = Product.of("PROD-101", "Mouse", 1200.0);
        Order order = new Order("ORD-1002", customer, LocalDate.now(), OrderStatus.PAID, 3000.0);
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
    @DisplayName("Should detect invalid entity constraints via Jakarta Validator and OrderItem setter")
    void shouldValidateEntityConstraints() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            Customer invalidCustomer = new Customer("  ", "Name", "+380501234567");
            assertFalse(validator.validate(invalidCustomer).isEmpty());
        }

        Customer customer = new Customer("user@test.com", "User", "+380501234567");
        Product product = Product.of("PROD-102", "Keyboard", 500.0);
        Order order = new Order("ORD-1003", customer, LocalDate.now(), OrderStatus.NEW, 500.0);
        OrderItem item = new OrderItem(order, product, 2, 500.0);
        assertThrows(IllegalArgumentException.class, () -> item.setQuantity(-1));
        assertEquals(2, item.getQuantity());
    }
}
