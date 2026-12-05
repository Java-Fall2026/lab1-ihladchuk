package ua.store;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.store.exception.DuplicateIdentityException;
import ua.store.model.Customer;
import ua.store.model.Order;
import ua.store.model.OrderStatus;
import ua.store.model.Product;
import ua.store.repository.GenericRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenericRepositoryTest {

    @Test
    @DisplayName("Should add item and find it by identity")
    void shouldAddAndFindByIdentity() {
        GenericRepository<Product> repo = new GenericRepository<>(Product.class, Product::getSku);
        Product product = Product.of("SKU-1", "Laptop", 25000.0);

        repo.add(product);
        Optional<Product> found = repo.findByIdentity("SKU-1");

        assertTrue(found.isPresent());
        assertEquals(product, found.get());
        assertEquals(1, repo.size());
    }

    @Test
    @DisplayName("Should return empty Optional when identity is absent")
    void shouldReturnEmptyWhenNotFound() {
        GenericRepository<Customer> repo = new GenericRepository<>(Customer.class, Customer::email);

        Optional<Customer> found = repo.findByIdentity("missing@mail.com");

        assertTrue(found.isEmpty());
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when adding null or blank identity")
    void shouldRejectNullAndBlankIdentity() {
        GenericRepository<Customer> repo = new GenericRepository<>(Customer.class, c -> "  ");

        assertThrows(IllegalArgumentException.class, () -> repo.add(null));
        assertThrows(IllegalArgumentException.class,
                () -> repo.add(new Customer("a@b.com", "Ivan", "123")));
    }

    @Test
    @DisplayName("Should throw DuplicateIdentityException on duplicate add")
    void shouldThrowOnDuplicateAdd() {
        GenericRepository<Product> repo = new GenericRepository<>(Product.class, Product::getSku);
        repo.add(Product.of("SKU-1", "Laptop", 25000.0));

        DuplicateIdentityException ex = assertThrows(
                DuplicateIdentityException.class,
                () -> repo.add(Product.of("sku-1", "Other Laptop", 26000.0)));

        assertTrue(ex.getMessage().contains("Product"));
        assertTrue(ex.getMessage().contains("SKU-1"));
    }

    @Test
    @DisplayName("Should return false and keep size unchanged when addIfAbsent sees duplicate")
    void shouldIgnoreDuplicateInAddIfAbsent() {
        GenericRepository<Product> repo = new GenericRepository<>(Product.class, Product::getSku);
        repo.add(Product.of("SKU-1", "Mouse", 500.0));

        boolean added = repo.addIfAbsent(Product.of("SKU-1", "Mouse 2", 600.0));

        assertFalse(added);
        assertEquals(1, repo.size());
    }

    @Test
    @DisplayName("Should remove existing item and return false for missing item")
    void shouldRemoveExistingAndMissingItems() {
        GenericRepository<Product> repo = new GenericRepository<>(Product.class, Product::getSku);
        repo.add(Product.of("SKU-1", "Mouse", 500.0));

        assertTrue(repo.removeByIdentity("SKU-1"));
        assertEquals(0, repo.size());
        assertFalse(repo.removeByIdentity("SKU-1"));
    }

    @Test
    @DisplayName("Should not allow mutating repository state through findAll result")
    void shouldProtectStateFromFindAllMutation() {
        GenericRepository<Product> repo = new GenericRepository<>(Product.class, Product::getSku);
        repo.add(Product.of("SKU-1", "Mouse", 500.0));

        List<Product> all = repo.findAll();

        assertThrows(UnsupportedOperationException.class, all::clear);
        assertEquals(1, repo.size());
    }

    @Test
    @DisplayName("Should support multiple domain types using the same repository class")
    void shouldWorkWithDifferentDomainTypes() {
        GenericRepository<Customer> customers = new GenericRepository<>(Customer.class, Customer::email);
        GenericRepository<Order> orders = new GenericRepository<>(Order.class, Order::getOrderId);

        Customer customer = new Customer("ivan@mail.com", "Ivan", "+380501234567");
        Order order = new Order("ORD-1", customer, LocalDate.now(), OrderStatus.NEW, 1000.0);

        customers.add(customer);
        orders.add(order);

        assertEquals(customer, customers.findByIdentity("ivan@mail.com").orElseThrow());
        assertEquals(order, orders.findByIdentity("ORD-1").orElseThrow());
    }

    @Test
    @DisplayName("Should add collection and copy items between repositories")
    void shouldAddAllAndCopyAll() {
        GenericRepository<Product> source = new GenericRepository<>(Product.class, Product::getSku);
        GenericRepository<Product> target = new GenericRepository<>(Product.class, Product::getSku);

        source.addAll(List.of(
                Product.of("SKU-1", "Mouse", 500.0),
                Product.of("SKU-2", "Keyboard", 1000.0)));
        GenericRepository.copyAll(source, target);

        assertEquals(2, target.size());
        assertTrue(target.findByIdentity("SKU-2").isPresent());
    }
}
